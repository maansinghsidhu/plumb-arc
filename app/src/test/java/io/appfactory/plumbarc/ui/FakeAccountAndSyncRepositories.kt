package io.appfactory.plumbarc.ui

import android.app.Activity
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.data.preferences.UserPreferences
import io.appfactory.plumbarc.platform.AccountAuthRepository
import io.appfactory.plumbarc.platform.AccountState
import io.appfactory.plumbarc.platform.AuthProviderType
import io.appfactory.plumbarc.platform.CloudSyncRepository
import io.appfactory.plumbarc.platform.CloudSyncState
import io.appfactory.plumbarc.platform.DeleteAccountResult
import io.appfactory.plumbarc.platform.SyncStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class FakeAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = true
    override val supportsCloudAccount: Boolean = true

    var nextAuthError: String? = null
    var nextReauthError: String? = null
    var requireRecentLoginOnDelete: Boolean = false
    val eventLog: MutableList<String> = mutableListOf()

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> = completeSignIn(
        uid = "google-uid-1",
        displayName = "Google Carpenter",
        email = "builder@gmail.com",
        provider = "Google",
        providerType = AuthProviderType.GOOGLE,
    )

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        completeSignIn(
            uid = "email-uid-1",
            displayName = email.substringBefore("@").ifBlank { "Builder" },
            email = email,
            provider = "Email & Password",
            providerType = AuthProviderType.EMAIL_PASSWORD,
        )

    override suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn> = completeSignIn(
        uid = "email-uid-2",
        displayName = displayName.ifBlank { "New Builder" },
        email = email,
        provider = "Email & Password",
        providerType = AuthProviderType.EMAIL_PASSWORD,
    )

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        val err = nextReauthError
        if (err != null) return Result.failure(IllegalStateException(err))
        requireRecentLoginOnDelete = false
        eventLog.add("reauthGoogle")
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        val err = nextReauthError
        if (err != null) return Result.failure(IllegalStateException(err))
        requireRecentLoginOnDelete = false
        eventLog.add("reauthPassword")
        return Result.success(Unit)
    }

    override suspend fun deleteAccount(
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): Result<DeleteAccountResult> {
        val signedIn = _accountState.value as? AccountState.SignedIn
        return when {
            signedIn == null -> Result.failure(IllegalStateException("Not signed in"))
            requireRecentLoginOnDelete -> {
                eventLog.add("deleteRequiresRecentLogin")
                Result.success(DeleteAccountResult.RequiresRecentLogin(signedIn.providerType, signedIn.email))
            }
            else -> {
                val cloudResult = onBeforeDeleteAuthUser(signedIn.uid)
                if (cloudResult.isFailure) {
                    Result.failure(cloudResult.exceptionOrNull() ?: IllegalStateException("Cloud wipe failed"))
                } else {
                    eventLog.add("deleteAuthUser")
                    _accountState.value = AccountState.SignedOut
                    Result.success(DeleteAccountResult.Deleted)
                }
            }
        }
    }

    override suspend fun signOut() {
        eventLog.add("signOut")
        _accountState.value = AccountState.SignedOut
    }

    private fun completeSignIn(
        uid: String,
        displayName: String,
        email: String,
        provider: String,
        providerType: AuthProviderType,
    ): Result<AccountState.SignedIn> {
        val err = nextAuthError
        return if (err != null) {
            Result.failure(IllegalArgumentException(err))
        } else {
            val signedIn =
                AccountState.SignedIn(
                    uid = uid,
                    displayName = displayName,
                    email = email,
                    provider = provider,
                    providerType = providerType,
                    isPreviewSession = false,
                )
            _accountState.value = signedIn
            Result.success(signedIn)
        }
    }
}

internal class FakeCloudSyncRepository(private val eventLog: MutableList<String>) : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState(isSupported = true))
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    var deleteCloudDataCalls: Int = 0
    var clearMetadataCalls: Int = 0

    override suspend fun syncNow(
        uid: String,
        isPreview: Boolean,
        logs: List<SurfaceLogEntity>,
        preferences: UserPreferences,
    ): Result<Long> {
        val nowMs = 1_700_000_000_000L
        _syncState.value =
            CloudSyncState(
                isSupported = true,
                status = SyncStatus.Synced(nowMs, "Synced ${logs.size} logs"),
                lastSyncedAtEpochMs = nowMs,
            )
        eventLog.add("syncNow")
        return Result.success(nowMs)
    }

    override suspend fun deleteUserCloudData(uid: String, isPreview: Boolean): Result<Unit> {
        deleteCloudDataCalls += 1
        eventLog.add("deleteUserCloudData:$uid")
        return Result.success(Unit)
    }

    override suspend fun clearLocalSyncMetadata() {
        clearMetadataCalls += 1
        eventLog.add("clearLocalSyncMetadata")
        _syncState.value = CloudSyncState(isSupported = true, status = SyncStatus.Idle, lastSyncedAtEpochMs = null)
    }
}
