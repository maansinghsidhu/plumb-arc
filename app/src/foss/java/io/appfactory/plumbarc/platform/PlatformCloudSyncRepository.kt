package io.appfactory.plumbarc.platform

import android.content.Context
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.data.preferences.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-network, 100% FOSS cloud-sync stub (replaced in FOSS UI with Local JSON Backup).
 */
class PlatformCloudSyncRepository(@Suppress("UNUSED_PARAMETER") context: Context? = null) : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState(isSupported = false))
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override suspend fun syncNow(
        uid: String,
        isPreview: Boolean,
        logs: List<SurfaceLogEntity>,
        preferences: UserPreferences,
    ): Result<Long> = Result.failure(UnsupportedOperationException("FOSS build operates offline with local backup."))

    override suspend fun deleteUserCloudData(uid: String, isPreview: Boolean): Result<Unit> = Result.success(Unit)

    override suspend fun clearLocalSyncMetadata() {
        _syncState.value = CloudSyncState(isSupported = false)
    }
}
