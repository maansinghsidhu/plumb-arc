package io.appfactory.plumbarc.platform

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.plumbarc.BuildConfig
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.data.preferences.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Play-flavor Cloud Sync repository backed exclusively by Named Firestore Database
 * `BuildConfig.FIRESTORE_DATABASE_ID` (`plumb-arc`), strictly scoped to `/users/{uid}/...`.
 */
class PlatformCloudSyncRepository(private val context: Context) : CloudSyncRepository {
    companion object {
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_BACKUPS = "backups"
        private const val COLLECTION_PREFS = "preferences"
        private const val DOC_BACKUP = "plumbarc-snapshot"
        private const val DOC_PREFS = "instrument-settings"
        internal const val FIRESTORE_BATCH_LIMIT = 500
        internal const val MAX_BACKUP_JSON_BYTES = 900_000
    }

    internal data class BoundedPayload(val payloadJson: String, val includedCount: Int, val totalCount: Int)

    private val json = Json { encodeDefaults = true }
    private val _syncState = MutableStateFlow(CloudSyncState(isSupported = true))
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    private fun isolatedFirestore(): FirebaseFirestore {
        val app = FirebaseApp.getInstance()
        return FirebaseFirestore.getInstance(app, BuildConfig.FIRESTORE_DATABASE_ID)
    }

    internal fun buildBoundedBackupPayload(
        logs: List<SurfaceLogEntity>,
        exportedAtEpochMs: Long,
        maxBytes: Int = MAX_BACKUP_JSON_BYTES,
    ): BoundedPayload {
        fun encodeSubset(count: Int): String {
            val payload =
                CloudBackupPayload(
                    exportedAtEpochMs = exportedAtEpochMs,
                    logs =
                    logs.take(count).map {
                        CloudSurfaceLogDto(
                            title = it.title,
                            projectTag = it.projectTag,
                            rollDeg = it.rollDeg,
                            pitchDeg = it.pitchDeg,
                            activeAngleDeg = it.activeAngleDeg,
                            unitName = it.unitName,
                            notes = it.notes,
                            createdAtEpochMs = it.createdAtEpochMs,
                        )
                    },
                )
            return json.encodeToString(payload)
        }

        val fullJson = encodeSubset(logs.size)
        if (fullJson.toByteArray(Charsets.UTF_8).size <= maxBytes) {
            return BoundedPayload(
                payloadJson = fullJson,
                includedCount = logs.size,
                totalCount = logs.size,
            )
        }

        var low = 0
        var high = logs.size
        var bestCount = 0
        var bestJson = encodeSubset(0)
        while (low <= high) {
            val mid = (low + high) ushr 1
            val candidate = encodeSubset(mid)
            if (candidate.toByteArray(Charsets.UTF_8).size <= maxBytes) {
                bestCount = mid
                bestJson = candidate
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        check(bestJson.toByteArray(Charsets.UTF_8).size <= maxBytes) {
            "Cloud backup payload exceeds Firestore 1 MiB document size limit."
        }
        return BoundedPayload(
            payloadJson = bestJson,
            includedCount = bestCount,
            totalCount = logs.size,
        )
    }

    override suspend fun syncNow(
        uid: String,
        isPreview: Boolean,
        logs: List<SurfaceLogEntity>,
        preferences: UserPreferences,
    ): Result<Long> {
        val nowMs = System.currentTimeMillis()
        _syncState.value = _syncState.value.copy(status = SyncStatus.Syncing)

        if (isPreview || FirebaseApp.getApps(context).isEmpty()) {
            val summary = "Preview backup ready (${logs.size} surface logs)"
            _syncState.value =
                CloudSyncState(
                    isSupported = true,
                    status = SyncStatus.Synced(nowMs, summary),
                    lastSyncedAtEpochMs = nowMs,
                )
            return Result.success(nowMs)
        }

        return runCatching {
            val db = isolatedFirestore()
            val bounded = buildBoundedBackupPayload(logs = logs, exportedAtEpochMs = nowMs)
            val backupDoc =
                mapOf(
                    "updatedAtMs" to nowMs,
                    "payloadJson" to bounded.payloadJson,
                    "itemCount" to bounded.includedCount,
                    "totalLocalCount" to bounded.totalCount,
                )
            val prefsDoc =
                mapOf(
                    "updatedAtMs" to nowMs,
                    "selectedUnit" to preferences.selectedUnit.name,
                    "levelMode" to preferences.levelMode.name,
                    "hapticDetentsEnabled" to preferences.hapticDetentsEnabled,
                    "audioToneEnabled" to preferences.audioToneEnabled,
                    "themeMode" to preferences.themeMode.name,
                    "dynamicColorEnabled" to preferences.dynamicColorEnabled,
                    "calRollOffsetDeg" to preferences.calibration.rollOffsetDeg,
                    "calPitchOffsetDeg" to preferences.calibration.pitchOffsetDeg,
                    "calTwoPoint" to preferences.calibration.isTwoPointCalibrated,
                )
            val userRef = db.collection(COLLECTION_USERS).document(uid)
            val batch = db.batch()
            batch.set(userRef.collection(COLLECTION_BACKUPS).document(DOC_BACKUP), backupDoc)
            batch.set(userRef.collection(COLLECTION_PREFS).document(DOC_PREFS), prefsDoc)
            batch.commit().await()

            val summary =
                if (bounded.includedCount < bounded.totalCount) {
                    "Synced ${bounded.includedCount}/${bounded.totalCount} recent logs (1 MiB cap)"
                } else {
                    "Synced ${logs.size} logs & calibration to cloud"
                }
            _syncState.value =
                CloudSyncState(
                    isSupported = true,
                    status = SyncStatus.Synced(nowMs, summary),
                    lastSyncedAtEpochMs = nowMs,
                )
            nowMs
        }.recoverCatching {
            val friendly = "Cloud sync paused — check your connection and try again."
            _syncState.value = _syncState.value.copy(status = SyncStatus.Error(friendly))
            throw IllegalStateException(friendly, it)
        }
    }

    override suspend fun deleteUserCloudData(uid: String, isPreview: Boolean): Result<Unit> {
        if (isPreview || FirebaseApp.getApps(context).isEmpty()) {
            clearLocalSyncMetadata()
            return Result.success(Unit)
        }

        return runCatching {
            val db = isolatedFirestore()
            val userRef = db.collection(COLLECTION_USERS).document(uid)
            val backupsSnap = userRef.collection(COLLECTION_BACKUPS).get().await()
            val prefsSnap = userRef.collection(COLLECTION_PREFS).get().await()
            val docRefs = backupsSnap.documents.map { it.reference } + prefsSnap.documents.map { it.reference }
            docRefs.chunked(FIRESTORE_BATCH_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            clearLocalSyncMetadata()
            Unit
        }.recoverCatching {
            throw IllegalStateException(
                "Could not remove synced cloud backups right now. Check your connection and try again.",
                it,
            )
        }
    }

    override suspend fun clearLocalSyncMetadata() {
        _syncState.value = CloudSyncState(isSupported = true, status = SyncStatus.Idle, lastSyncedAtEpochMs = null)
    }
}
