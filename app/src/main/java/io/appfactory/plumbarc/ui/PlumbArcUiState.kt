package io.appfactory.plumbarc.ui

import android.app.Activity
import io.appfactory.plumbarc.data.export.SpecSheetExportResult
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.data.preferences.ThemeMode
import io.appfactory.plumbarc.data.preferences.UserPreferences
import io.appfactory.plumbarc.domain.engine.CarpentryMathEngine
import io.appfactory.plumbarc.domain.model.AdvisorQueryType
import io.appfactory.plumbarc.domain.model.AdvisorResponse
import io.appfactory.plumbarc.domain.model.LevelMode
import io.appfactory.plumbarc.domain.model.LevelReading
import io.appfactory.plumbarc.domain.model.MiterInput
import io.appfactory.plumbarc.domain.model.MiterMode
import io.appfactory.plumbarc.domain.model.MiterResult
import io.appfactory.plumbarc.domain.model.RampInput
import io.appfactory.plumbarc.domain.model.RampResult
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.domain.model.StairInput
import io.appfactory.plumbarc.domain.model.StairRampMode
import io.appfactory.plumbarc.domain.model.StairResult
import io.appfactory.plumbarc.platform.AccountState
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.BillingCatalogState
import io.appfactory.plumbarc.platform.BillingPlanOption
import io.appfactory.plumbarc.platform.CloudSyncState
import io.appfactory.plumbarc.platform.DeleteAccountResult
import io.appfactory.plumbarc.platform.EntitlementSource

data class PlumbArcUiState(
    val preferences: UserPreferences = UserPreferences(),
    val reading: LevelReading = LevelReading(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val selectedBillingPlan: BillingPlanOption = BillingPlanOption.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val cloudSyncState: CloudSyncState = CloudSyncState(),
    val supportsCloudAccount: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val authInfoMessage: String? = null,
    val authSucceededEvent: Boolean = false,
    val deleteAccountReauthRequired: DeleteAccountResult.RequiresRecentLogin? = null,
    val hasHardwareSensor: Boolean = true,
    val calibrationStepPending: Boolean = false,
    val miterInput: MiterInput = MiterInput(),
    val miterResult: MiterResult = CarpentryMathEngine.calculateMiter(MiterInput()),
    val stairRampMode: StairRampMode = StairRampMode.STAIR_STRINGER,
    val stairInput: StairInput = StairInput(),
    val stairResult: StairResult = CarpentryMathEngine.calculateStairStringer(StairInput()),
    val rampInput: RampInput = RampInput(),
    val rampResult: RampResult = CarpentryMathEngine.calculateAdaRamp(RampInput()),
    val advisorLoading: Boolean = false,
    val advisorResponse: AdvisorResponse? = null,
    val advisorQuestion: String = "",
    val logs: List<SurfaceLogEntity> = emptyList(),
    val selectedLogTag: String = "All",
    val latestExportResult: SpecSheetExportResult? = null,
    val statusMessage: String? = null,
    val statusUiText: UiText? = null,
) {
    val isPro: Boolean
        get() = tier == AppTier.PRO

    val filteredLogs: List<SurfaceLogEntity>
        get() =
            if (selectedLogTag == "All") {
                logs
            } else {
                logs.filter { it.projectTag.equals(selectedLogTag, ignoreCase = true) }
            }
}

sealed interface PlumbArcAction {
    data class SelectMode(val mode: LevelMode) : PlumbArcAction

    data class SelectUnit(val unit: SlopeUnit) : PlumbArcAction

    data object ToggleHold : PlumbArcAction

    data object ToggleTare : PlumbArcAction

    data object CaptureTwoPointCalibration : PlumbArcAction

    data object ResetCalibration : PlumbArcAction

    data object DismissOnboarding : PlumbArcAction

    data class SetSimulationMode(val enabled: Boolean) : PlumbArcAction

    data class SetSimulatedAngles(val rollDeg: Double, val pitchDeg: Double) : PlumbArcAction

    data class SetHapticDetents(val enabled: Boolean) : PlumbArcAction

    data class SetAudioTone(val enabled: Boolean) : PlumbArcAction

    data class SetThemeMode(val mode: ThemeMode) : PlumbArcAction

    data class SetDynamicColor(val enabled: Boolean) : PlumbArcAction

    data class SetPreviewTier(val tier: AppTier) : PlumbArcAction

    data class SelectPlan(val plan: BillingPlanOption) : PlumbArcAction

    data class PurchasePlan(val plan: BillingPlanOption, val activity: Activity?) : PlumbArcAction

    data object SilentRefreshEntitlements : PlumbArcAction

    data object RefreshEntitlements : PlumbArcAction

    data class SetMiterMode(val mode: MiterMode) : PlumbArcAction

    data class UpdateWallCorner(val deg: Double) : PlumbArcAction

    data class UpdateSpringAngle(val deg: Double) : PlumbArcAction

    data class SetStairRampMode(val mode: StairRampMode) : PlumbArcAction

    data class UpdateStairRise(val inches: Double) : PlumbArcAction

    data class UpdateStairTread(val inches: Double) : PlumbArcAction

    data class UpdateRampRise(val inches: Double) : PlumbArcAction

    data class UpdateRampRatio(val ratio: Double) : PlumbArcAction

    data class UpdateAdvisorQuestion(val text: String) : PlumbArcAction

    data class RunAiAdvisor(val queryType: AdvisorQueryType) : PlumbArcAction

    data class SaveCurrentReading(val title: String, val projectTag: String, val notes: String) : PlumbArcAction

    data class DeleteLog(val id: Long) : PlumbArcAction

    data class SelectLogTag(val tag: String) : PlumbArcAction

    data object ExportPdf : PlumbArcAction

    data object ExportPng : PlumbArcAction

    data object ExportLocalBackup : PlumbArcAction

    data object ClearExportCache : PlumbArcAction

    data object ClearLatestExport : PlumbArcAction

    data class SignIn(val activity: Activity?) : PlumbArcAction

    data class SignInWithEmail(val email: String, val password: String) : PlumbArcAction

    data class CreateAccountWithEmail(val email: String, val password: String, val displayName: String) :
        PlumbArcAction

    data class SendPasswordReset(val email: String) : PlumbArcAction

    data object ClearAuthMessages : PlumbArcAction

    data object ConsumeAuthSuccessEvent : PlumbArcAction

    data object SyncCloudNow : PlumbArcAction

    data object SignOut : PlumbArcAction

    data object RequestDeleteAccount : PlumbArcAction

    data class ReauthGoogleAndDelete(val activity: Activity?) : PlumbArcAction

    data class ReauthPasswordAndDelete(val password: String) : PlumbArcAction

    data object DismissDeleteAccountReauth : PlumbArcAction

    data class ShowStatusMessage(val message: String) : PlumbArcAction

    data object ClearStatusMessage : PlumbArcAction
}
