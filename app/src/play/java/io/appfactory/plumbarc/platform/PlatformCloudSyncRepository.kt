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
    }

    private val json = Json { encodeDefaults = true }
    private val _syncState = MutableStateFlow(CloudSyncState(isSupported = true))
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    private fun isolatedFirestore(): FirebaseFirestore {
        val app = FirebaseApp.getInstance()
        return FirebaseFirestore.getInstance(app, BuildConfig.FIRESTORE_DATABASE_ID)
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
            val payload =
                CloudBackupPayload(
                    exportedAtEpochMs = nowMs,
                    logs =
                    logs.map {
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
            val backupDoc =
                mapOf(
                    "updatedAtMs" to nowMs,
                    "payloadJson" to json.encodeToString(payload),
                    "itemCount" to logs.size,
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

            val summary = "Synced ${logs.size} logs & calibration to cloud"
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
            val batch = db.batch()
            backupsSnap.documents.forEach { batch.delete(it.reference) }
            prefsSnap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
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
