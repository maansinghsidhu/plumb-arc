package io.appfactory.plumbarc.platform

import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.data.preferences.UserPreferences
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

sealed interface SyncStatus {
    data object Idle : SyncStatus

    data object Syncing : SyncStatus

    data class Synced(val timestampEpochMs: Long, val summary: String) : SyncStatus

    data class Error(val message: String) : SyncStatus
}

data class CloudSyncState(
    val isSupported: Boolean = false,
    val status: SyncStatus = SyncStatus.Idle,
    val lastSyncedAtEpochMs: Long? = null,
)

@Serializable
data class CloudSurfaceLogDto(
    val title: String,
    val projectTag: String,
    val rollDeg: Double,
    val pitchDeg: Double,
    val activeAngleDeg: Double,
    val unitName: String,
    val notes: String,
    val createdAtEpochMs: Long,
)

@Serializable
data class CloudBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val appId: String = "io.appfactory.plumbarc",
    val logs: List<CloudSurfaceLogDto>,
)

/**
 * Isolated per-app cloud backup and preferences sync abstraction.
 * `play` writes exclusively to Named Firestore Database `plumb-arc` under `/users/{uid}/...`.
 * `foss` stays 100% offline with zero Firebase or network code.
 */
interface CloudSyncRepository {
    val syncState: StateFlow<CloudSyncState>

    suspend fun syncNow(
        uid: String,
        isPreview: Boolean,
        logs: List<SurfaceLogEntity>,
        preferences: UserPreferences,
    ): Result<Long>

    suspend fun deleteUserCloudData(uid: String, isPreview: Boolean): Result<Unit>

    suspend fun clearLocalSyncMetadata()
}
