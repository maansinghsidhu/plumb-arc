package io.appfactory.plumbarc.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthProviderType {
    GOOGLE,
    EMAIL_PASSWORD,
    PREVIEW,
    LOCAL,
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val providerType: AuthProviderType = AuthProviderType.LOCAL,
        val isPreviewSession: Boolean = false,
    ) : AccountState
}

sealed interface DeleteAccountResult {
    data object Deleted : DeleteAccountResult

    data class RequiresRecentLogin(val providerType: AuthProviderType, val email: String) : DeleteAccountResult
}

/**
 * Optional Google OAuth + Email/Password Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile storage and
 * `play` uses Credential Manager + tenant-isolated Firebase Auth (with preview fallback until configured).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val isFirebaseConfigured: Boolean
    val supportsCloudAccount: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn> = signInWithGoogle(activity)

    suspend fun signInWithGoogle(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activity: Activity? = null): Result<Unit>

    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    suspend fun deleteAccount(
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): Result<DeleteAccountResult>

    suspend fun signOut()
}
