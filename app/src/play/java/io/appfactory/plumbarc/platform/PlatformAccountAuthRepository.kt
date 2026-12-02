package io.appfactory.plumbarc.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import io.appfactory.plumbarc.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

/**
 * Play-flavor Google OAuth (Credential Manager) + Email/Password Firebase Auth repository.
 * Enforces Identity Platform tenant isolation via `BuildConfig.FIREBASE_TENANT_ID` (`plumb-arc-4mabx`).
 * Falls back cleanly to Local Preview mode when `google-services.json` is absent in public CI.
 */
class PlatformAccountAuthRepository(private val context: Context) : AccountAuthRepository {
    companion object {
        private const val MIN_PASSWORD_LENGTH = 6
        private const val RECENT_LOGIN_MAX_AGE_MS = 4 * 60_000L
        private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val supportsCloudAccount: Boolean = true

    private var lastReauthEpochMs: Long = 0L

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    private val isFirebaseAppReady: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    override val isFirebaseConfigured: Boolean
        get() = resolveWebClientId().isNotBlank() && isFirebaseAppReady

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    init {
        if (isFirebaseAppReady) {
            tenantAuth().currentUser?.let { user ->
                _accountState.value = user.toSignedInState()
            }
        }
    }

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        if (!isFirebaseConfigured || activity == null) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-google-user",
                    displayName = "Workshop Preview",
                    email = "preview@plumbarc.local",
                    provider = "Google Preview (Offline)",
                    providerType = AuthProviderType.PREVIEW,
                    isPreviewSession = true,
                )
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val googleCred = requestGoogleCredential(activity)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
            val user = checkNotNull(authResult.user) { "Sign-in succeeded but user profile was missing." }
            lastReauthEpochMs = System.currentTimeMillis()
            val signedIn = user.toSignedInState(fallbackName = googleCred.displayName, fallbackEmail = googleCred.id)
            _accountState.value = signedIn
            signedIn
        }.mapFriendlyError()
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        validateCredentials(cleanEmail, password)?.let { return Result.failure(IllegalArgumentException(it)) }

        if (!isFirebaseAppReady) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-email-${cleanEmail.hashCode()}",
                    displayName = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
                    email = cleanEmail,
                    provider = "Email Preview (Offline)",
                    providerType = AuthProviderType.PREVIEW,
                    isPreviewSession = true,
                )
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val authResult = tenantAuth().signInWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(authResult.user) { "Sign-in succeeded but account was unavailable." }
            lastReauthEpochMs = System.currentTimeMillis()
            val signedIn = user.toSignedInState(fallbackEmail = cleanEmail)
            _accountState.value = signedIn
            signedIn
        }.mapFriendlyError()
    }

    override suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanName = displayName.trim()
        validateCredentials(cleanEmail, password)?.let { return Result.failure(IllegalArgumentException(it)) }

        if (!isFirebaseAppReady) {
            val resolvedName = cleanName.ifBlank { cleanEmail.substringBefore("@") }
            val preview =
                AccountState.SignedIn(
                    uid = "preview-email-${cleanEmail.hashCode()}",
                    displayName = resolvedName,
                    email = cleanEmail,
                    provider = "Email Preview (Offline)",
                    providerType = AuthProviderType.PREVIEW,
                    isPreviewSession = true,
                )
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val authResult = tenantAuth().createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(authResult.user) { "Account created but profile was unavailable." }
            if (cleanName.isNotBlank()) {
                user.updateProfile(userProfileChangeRequest { this.displayName = cleanName }).await()
            }
            lastReauthEpochMs = System.currentTimeMillis()
            val signedIn = user.toSignedInState(fallbackName = cleanName.ifBlank { null }, fallbackEmail = cleanEmail)
            _accountState.value = signedIn
            signedIn
        }.mapFriendlyError()
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (!EMAIL_REGEX.matches(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address first."))
        }
        if (!isFirebaseAppReady) {
            return Result.success(Unit)
        }
        return runCatching {
            tenantAuth().sendPasswordResetEmail(cleanEmail).await()
            Unit
        }.mapFriendlyError()
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        if (!isFirebaseConfigured) {
            lastReauthEpochMs = System.currentTimeMillis()
            return Result.success(Unit)
        }
        if (activity == null) {
            return Result.failure(IllegalStateException("Unable to open Google verification right now."))
        }
        val user =
            tenantAuth().currentUser
                ?: return Result.failure(IllegalStateException("No signed-in account found."))
        return runCatching {
            val googleCred = requestGoogleCredential(activity)
            val credential = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            user.reauthenticate(credential).await()
            lastReauthEpochMs = System.currentTimeMillis()
            Unit
        }.mapFriendlyError()
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your current password to continue."))
        }
        if (!isFirebaseAppReady) {
            lastReauthEpochMs = System.currentTimeMillis()
            return Result.success(Unit)
        }
        val user =
            tenantAuth().currentUser
                ?: return Result.failure(IllegalStateException("No signed-in account found."))
        val email =
            user.email
                ?: return Result.failure(IllegalStateException("This account does not use a password."))
        return runCatching {
            val credential = EmailAuthProvider.getCredential(email, password)
            user.reauthenticate(credential).await()
            lastReauthEpochMs = System.currentTimeMillis()
            Unit
        }.mapFriendlyError()
    }

    override suspend fun deleteAccount(
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): Result<DeleteAccountResult> {
        val currentState = _accountState.value as? AccountState.SignedIn
            ?: return Result.success(DeleteAccountResult.Deleted)

        if (!isFirebaseAppReady || currentState.isPreviewSession) {
            onBeforeDeleteAuthUser(currentState.uid)
            lastReauthEpochMs = 0L
            _accountState.value = AccountState.SignedOut
            return Result.success(DeleteAccountResult.Deleted)
        }

        val user = tenantAuth().currentUser
        if (user == null) {
            lastReauthEpochMs = 0L
            _accountState.value = AccountState.SignedOut
            return Result.success(DeleteAccountResult.Deleted)
        }

        val providerType = user.resolveProviderType()
        if (!hasRecentLogin(user)) {
            return Result.success(DeleteAccountResult.RequiresRecentLogin(providerType, user.email.orEmpty()))
        }

        val cloudCleanup = onBeforeDeleteAuthUser(user.uid)
        if (cloudCleanup.isFailure) {
            return Result.failure(
                cloudCleanup.exceptionOrNull()
                    ?: IllegalStateException("Could not remove synced cloud backups before account deletion."),
            )
        }

        return try {
            user.delete().await()
            lastReauthEpochMs = 0L
            _accountState.value = AccountState.SignedOut
            Result.success(DeleteAccountResult.Deleted)
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            Result.success(DeleteAccountResult.RequiresRecentLogin(providerType, user.email.orEmpty()))
        } catch (error: Throwable) {
            Result.failure(IllegalStateException(mapFriendlyAuthMessage(error), error))
        }
    }

    override suspend fun signOut() {
        if (isFirebaseAppReady) {
            tenantAuth().signOut()
        }
        lastReauthEpochMs = 0L
        _accountState.value = AccountState.SignedOut
    }

    private suspend fun requestGoogleCredential(activity: Activity): GoogleIdTokenCredential {
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(resolveWebClientId())
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val credentialManager = CredentialManager.create(activity)
        val response = credentialManager.getCredential(activity, request)
        return GoogleIdTokenCredential.createFrom(response.credential.data)
    }

    private fun hasRecentLogin(user: FirebaseUser): Boolean {
        val cutoff = System.currentTimeMillis() - RECENT_LOGIN_MAX_AGE_MS
        val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
        return lastReauthEpochMs >= cutoff || lastSignIn >= cutoff
    }

    private fun FirebaseUser.resolveProviderType(): AuthProviderType {
        val isGoogle = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
        return if (isGoogle) AuthProviderType.GOOGLE else AuthProviderType.EMAIL_PASSWORD
    }

    private fun FirebaseUser.toSignedInState(
        fallbackName: String? = null,
        fallbackEmail: String? = null,
    ): AccountState.SignedIn {
        val type = resolveProviderType()
        val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: fallbackEmail.orEmpty()
        val resolvedName =
            displayName?.takeIf { it.isNotBlank() }
                ?: fallbackName?.takeIf { it.isNotBlank() }
                ?: resolvedEmail.substringBefore("@").ifBlank { "PlumbArc User" }
        val providerLabel = if (type == AuthProviderType.GOOGLE) "Google · Cloud Sync" else "Email · Cloud Sync"
        return AccountState.SignedIn(
            uid = uid,
            displayName = resolvedName,
            email = resolvedEmail,
            provider = providerLabel,
            providerType = type,
            isPreviewSession = false,
        )
    }

    private fun validateCredentials(email: String, password: String): String? = when {
        !EMAIL_REGEX.matches(email) -> "Enter a valid email address."
        password.length < MIN_PASSWORD_LENGTH -> "Password must be at least $MIN_PASSWORD_LENGTH characters."
        else -> null
    }

    private fun <T> Result<T>.mapFriendlyError(): Result<T> = recoverCatching { error ->
        throw IllegalStateException(mapFriendlyAuthMessage(error), error)
    }

    private fun mapFriendlyAuthMessage(error: Throwable): String = when (error) {
        is IllegalArgumentException -> error.message ?: "Check your input and try again."
        is GetCredentialCancellationException -> "Google sign-in was cancelled."
        is NoCredentialException -> "No Google account found on this device. Try Email & Password instead."
        is FirebaseNetworkException -> "You appear to be offline. Connect to the internet and try again."
        is FirebaseAuthWeakPasswordException -> "Choose a stronger password (at least 6 characters)."
        is FirebaseAuthUserCollisionException -> "An account with this email already exists. Try signing in instead."
        is FirebaseAuthInvalidUserException -> "No account found with that email address."
        is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. Please check and try again."
        is FirebaseAuthRecentLoginRequiredException -> "Please verify your sign-in again before deleting your account."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a moment and try again."
        else -> "Unable to complete sign-in right now. Check your connection or continue offline."
    }
}
