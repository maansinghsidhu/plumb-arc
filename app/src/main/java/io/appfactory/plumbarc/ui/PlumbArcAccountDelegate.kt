package io.appfactory.plumbarc.ui

import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.platform.AccountAuthRepository
import io.appfactory.plumbarc.platform.AccountState
import io.appfactory.plumbarc.platform.CloudSyncRepository
import io.appfactory.plumbarc.platform.DeleteAccountResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class PlumbArcAccountDelegate(
    private val scope: CoroutineScope,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val localState: MutableStateFlow<PlumbArcUiState>,
    private val stateProvider: () -> PlumbArcUiState,
    private val postStatus: (String, UiText?) -> Unit,
) {
    fun handle(action: PlumbArcAction) {
        when (action) {
            is PlumbArcAction.SignIn -> runAuthFlow { accountAuthRepository.signInWithGoogle(action.activity) }
            is PlumbArcAction.SignInWithEmail ->
                runAuthFlow { accountAuthRepository.signInWithEmail(action.email, action.password) }
            is PlumbArcAction.CreateAccountWithEmail ->
                runAuthFlow {
                    accountAuthRepository.createAccountWithEmail(action.email, action.password, action.displayName)
                }
            is PlumbArcAction.SendPasswordReset -> sendPasswordReset(action.email)
            PlumbArcAction.ClearAuthMessages ->
                localState.update { it.copy(authError = null, authInfoMessage = null) }
            PlumbArcAction.ConsumeAuthSuccessEvent ->
                localState.update { it.copy(authSucceededEvent = false) }
            PlumbArcAction.SyncCloudNow -> syncCloudNow()
            PlumbArcAction.SignOut -> signOut()
            PlumbArcAction.RequestDeleteAccount -> deleteAccount()
            is PlumbArcAction.ReauthGoogleAndDelete ->
                reauthAndDelete { accountAuthRepository.reauthenticateWithGoogle(action.activity) }
            is PlumbArcAction.ReauthPasswordAndDelete ->
                reauthAndDelete { accountAuthRepository.reauthenticateWithPassword(action.password) }
            PlumbArcAction.DismissDeleteAccountReauth ->
                localState.update { it.copy(deleteAccountReauthRequired = null, authError = null) }
            else -> Unit
        }
    }

    private fun runAuthFlow(block: suspend () -> Result<AccountState.SignedIn>) {
        localState.update { it.copy(authLoading = true, authError = null, authInfoMessage = null) }
        scope.launch {
            block()
                .onSuccess { signedIn ->
                    localState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            authSucceededEvent = true,
                            latestExportResult = null,
                            statusMessage = "Signed in as ${signedIn.displayName}.",
                            statusUiText = UiText.Resource(R.string.status_signed_in, signedIn.displayName),
                        )
                    }
                }.onFailure { err ->
                    localState.update {
                        it.copy(
                            authLoading = false,
                            authError = err.message ?: "Unable to sign in right now.",
                        )
                    }
                }
        }
    }

    private fun sendPasswordReset(email: String) {
        localState.update { it.copy(authLoading = true, authError = null, authInfoMessage = null) }
        scope.launch {
            accountAuthRepository
                .sendPasswordReset(email)
                .onSuccess {
                    localState.update {
                        it.copy(
                            authLoading = false,
                            authInfoMessage = "Password reset link sent to ${email.trim()}. Check your inbox.",
                        )
                    }
                }.onFailure { err ->
                    localState.update {
                        it.copy(
                            authLoading = false,
                            authError = err.message ?: "Could not send password reset email.",
                        )
                    }
                }
        }
    }

    private fun syncCloudNow() {
        val state = stateProvider()
        val account = state.accountState as? AccountState.SignedIn ?: return
        scope.launch {
            cloudSyncRepository
                .syncNow(
                    uid = account.uid,
                    isPreview = account.isPreviewSession,
                    logs = state.logs,
                    preferences = state.preferences,
                ).onSuccess {
                    postStatus(
                        "Cloud backup synced (${state.logs.size} surface logs).",
                        UiText.Resource(R.string.status_cloud_synced, state.logs.size),
                    )
                }.onFailure { err ->
                    postStatus(err.message ?: "Cloud sync unavailable offline.", null)
                }
        }
    }

    private fun signOut() {
        scope.launch {
            accountAuthRepository.signOut()
            cloudSyncRepository.clearLocalSyncMetadata()
            postStatus(
                "Signed out. Your local logs and calibration remain safe on this device.",
                UiText.Resource(R.string.status_signed_out),
            )
        }
    }

    private fun deleteAccount() {
        val account = stateProvider().accountState as? AccountState.SignedIn ?: return
        localState.update { it.copy(authLoading = true, authError = null) }
        scope.launch {
            val result =
                accountAuthRepository.deleteAccount { uid ->
                    cloudSyncRepository.deleteUserCloudData(uid = uid, isPreview = account.isPreviewSession)
                }
            result
                .onSuccess { outcome -> handleDeleteOutcome(outcome) }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            authLoading = false,
                            latestExportResult = null,
                            statusMessage = err.message ?: "Could not delete account right now.",
                            statusUiText = null,
                        )
                    }
                }
        }
    }

    private fun handleDeleteOutcome(outcome: DeleteAccountResult) {
        when (outcome) {
            DeleteAccountResult.Deleted -> {
                scope.launch { cloudSyncRepository.clearLocalSyncMetadata() }
                localState.update {
                    it.copy(
                        authLoading = false,
                        deleteAccountReauthRequired = null,
                        latestExportResult = null,
                        statusMessage = "Cloud account and synced backups deleted. Offline mode active.",
                        statusUiText = UiText.Resource(R.string.status_account_deleted),
                    )
                }
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                localState.update {
                    it.copy(authLoading = false, deleteAccountReauthRequired = outcome)
                }
            }
        }
    }

    private fun reauthAndDelete(reauth: suspend () -> Result<Unit>) {
        localState.update { it.copy(authLoading = true, authError = null) }
        scope.launch {
            reauth()
                .onSuccess { deleteAccount() }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            authLoading = false,
                            authError = err.message ?: "Verification failed. Please try again.",
                        )
                    }
                }
        }
    }
}
