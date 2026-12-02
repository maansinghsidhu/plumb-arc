package io.appfactory.plumbarc.platform

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository(@Suppress("UNUSED_PARAMETER") context: Context? = null) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val supportsCloudAccount: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> = enableLocalProfile()

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        enableLocalProfile(displayName = email.substringBefore("@").ifBlank { "Local Profile" }, email = email)

    override suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn> =
        enableLocalProfile(displayName = displayName.ifBlank { "Local Profile" }, email = email)

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun deleteAccount(
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): Result<DeleteAccountResult> {
        _accountState.value = AccountState.SignedOut
        return Result.success(DeleteAccountResult.Deleted)
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    private fun enableLocalProfile(
        displayName: String = "Local Profile",
        email: String = "offline@local.device",
    ): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = displayName,
                email = email,
                provider = "Local (FOSS)",
                providerType = AuthProviderType.LOCAL,
                isPreviewSession = true,
            )
        _accountState.value = local
        return Result.success(local)
    }
}
