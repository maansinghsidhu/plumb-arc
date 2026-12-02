package io.appfactory.plumbarc.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.plumbarc.AppContainer
import io.appfactory.plumbarc.data.export.SpecSheetExporter
import io.appfactory.plumbarc.data.local.db.SurfaceLogDao
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.data.preferences.UserPreferences
import io.appfactory.plumbarc.data.preferences.UserPreferencesRepository
import io.appfactory.plumbarc.data.sensor.TiltSensorRepository
import io.appfactory.plumbarc.domain.engine.CarpentryMathEngine
import io.appfactory.plumbarc.domain.engine.SlopeMathEngine
import io.appfactory.plumbarc.domain.model.AdvisorQueryType
import io.appfactory.plumbarc.domain.model.AdvisorRequest
import io.appfactory.plumbarc.domain.model.CalibrationOffset
import io.appfactory.plumbarc.domain.model.LevelReading
import io.appfactory.plumbarc.domain.model.RelativeTare
import io.appfactory.plumbarc.domain.model.TiltSample
import io.appfactory.plumbarc.domain.model.TiltSource
import io.appfactory.plumbarc.platform.AccountAuthRepository
import io.appfactory.plumbarc.platform.AccountState
import io.appfactory.plumbarc.platform.AiAdvisorRepository
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.CloudSyncRepository
import io.appfactory.plumbarc.platform.CloudSyncState
import io.appfactory.plumbarc.platform.DistributionInfo
import io.appfactory.plumbarc.platform.EntitlementRepository
import io.appfactory.plumbarc.platform.EntitlementSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlumbArcDependencies(
    val preferencesRepository: UserPreferencesRepository,
    val entitlementRepository: EntitlementRepository,
    val accountAuthRepository: AccountAuthRepository,
    val cloudSyncRepository: CloudSyncRepository,
    val aiAdvisorRepository: AiAdvisorRepository,
    val surfaceLogDao: SurfaceLogDao,
    val tiltSensorRepository: TiltSensorRepository,
    val specSheetExporter: SpecSheetExporter,
)

private enum class ExportKind { PDF, PNG, JSON_BACKUP }

class PlumbArcViewModel(private val deps: PlumbArcDependencies) : ViewModel() {
    private val preferencesRepository = deps.preferencesRepository
    private val entitlementRepository = deps.entitlementRepository
    private val accountAuthRepository = deps.accountAuthRepository
    private val cloudSyncRepository = deps.cloudSyncRepository
    private val aiAdvisorRepository = deps.aiAdvisorRepository
    private val surfaceLogDao = deps.surfaceLogDao
    private val tiltSensorRepository = deps.tiltSensorRepository
    private val specSheetExporter = deps.specSheetExporter

    private val localState =
        MutableStateFlow(
            PlumbArcUiState(
                hasHardwareSensor = tiltSensorRepository.hasHardwareSensor,
                isBillingLive = entitlementRepository.isBillingLive,
                supportsCloudAccount = accountAuthRepository.supportsCloudAccount,
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
            ),
        )
    private val latestSample = MutableStateFlow(TiltSample())
    private val tareState = MutableStateFlow(RelativeTare())
    private val heldReading = MutableStateFlow<LevelReading?>(null)
    private var calibrationStepASample: TiltSample? = null

    private val accountDelegate =
        PlumbArcAccountDelegate(
            scope = viewModelScope,
            accountAuthRepository = accountAuthRepository,
            cloudSyncRepository = cloudSyncRepository,
            localState = localState,
            stateProvider = { uiState.value },
            postStatus = ::postStatus,
        )

    val uiState: StateFlow<PlumbArcUiState> =
        combine(
            preferencesRepository.preferences,
            tiltSensorRepository.observeHardwareTilt(),
            entitlementRepository.tier,
            entitlementRepository.source,
            accountAuthRepository.accountState,
            cloudSyncRepository.syncState,
            surfaceLogDao.observeAll(),
            localState,
            tareState,
            heldReading,
        ) { values ->
            val prefs = values[0] as UserPreferences
            val hwSample = values[1] as TiltSample
            val tier = values[2] as AppTier
            val source = values[3] as EntitlementSource
            val account = values[4] as AccountState
            val syncState = values[5] as CloudSyncState

            @Suppress("UNCHECKED_CAST")
            val logs = values[6] as List<SurfaceLogEntity>
            val state = values[7] as PlumbArcUiState
            val tare = values[8] as RelativeTare
            val held = values[9] as LevelReading?

            val activeSample =
                if (prefs.simulationModeEnabled) {
                    TiltSample(
                        rollDeg = prefs.simulatedRollDeg,
                        pitchDeg = prefs.simulatedPitchDeg,
                        source = TiltSource.SIMULATED,
                    )
                } else {
                    hwSample
                }
            latestSample.value = activeSample

            val liveReading =
                SlopeMathEngine.buildReading(
                    sample = activeSample,
                    mode = prefs.levelMode,
                    unit = prefs.selectedUnit,
                    calibration = prefs.calibration,
                    tare = tare,
                )
            val displayedReading = held?.copy(isHeld = true) ?: liveReading

            state.copy(
                preferences = prefs,
                reading = displayedReading,
                tier = tier,
                entitlementSource = source,
                isBillingLive = entitlementRepository.isBillingLive,
                accountState = account,
                cloudSyncState = syncState,
                supportsCloudAccount = accountAuthRepository.supportsCloudAccount,
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
                logs = logs,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue =
            PlumbArcUiState(
                hasHardwareSensor = tiltSensorRepository.hasHardwareSensor,
                isBillingLive = entitlementRepository.isBillingLive,
                supportsCloudAccount = accountAuthRepository.supportsCloudAccount,
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
            ),
        )

    fun onAction(action: PlumbArcAction) {
        when (action) {
            is PlumbArcAction.SelectMode,
            is PlumbArcAction.SelectUnit,
            PlumbArcAction.ToggleHold,
            PlumbArcAction.ToggleTare,
            PlumbArcAction.CaptureTwoPointCalibration,
            PlumbArcAction.ResetCalibration,
            PlumbArcAction.DismissOnboarding,
            is PlumbArcAction.SetSimulationMode,
            is PlumbArcAction.SetSimulatedAngles,
            -> handleLevelAction(action)

            is PlumbArcAction.SetMiterMode,
            is PlumbArcAction.UpdateWallCorner,
            is PlumbArcAction.UpdateSpringAngle,
            is PlumbArcAction.SetStairRampMode,
            is PlumbArcAction.UpdateStairRise,
            is PlumbArcAction.UpdateStairTread,
            is PlumbArcAction.UpdateRampRise,
            is PlumbArcAction.UpdateRampRatio,
            is PlumbArcAction.UpdateAdvisorQuestion,
            is PlumbArcAction.RunAiAdvisor,
            -> handleCarpentryAction(action)

            is PlumbArcAction.SaveCurrentReading,
            is PlumbArcAction.DeleteLog,
            is PlumbArcAction.SelectLogTag,
            PlumbArcAction.ExportPdf,
            PlumbArcAction.ExportPng,
            PlumbArcAction.ExportLocalBackup,
            PlumbArcAction.ClearExportCache,
            PlumbArcAction.ClearLatestExport,
            -> handleLogbookAndExportAction(action)

            is PlumbArcAction.SetHapticDetents,
            is PlumbArcAction.SetAudioTone,
            is PlumbArcAction.SetThemeMode,
            is PlumbArcAction.SetDynamicColor,
            is PlumbArcAction.SetPreviewTier,
            PlumbArcAction.RefreshEntitlements,
            PlumbArcAction.ClearStatusMessage,
            -> handleSettingsAction(action)

            is PlumbArcAction.SignIn,
            is PlumbArcAction.SignInWithEmail,
            is PlumbArcAction.CreateAccountWithEmail,
            is PlumbArcAction.SendPasswordReset,
            PlumbArcAction.ClearAuthMessages,
            PlumbArcAction.ConsumeAuthSuccessEvent,
            PlumbArcAction.SyncCloudNow,
            PlumbArcAction.SignOut,
            PlumbArcAction.RequestDeleteAccount,
            is PlumbArcAction.ReauthGoogleAndDelete,
            is PlumbArcAction.ReauthPasswordAndDelete,
            PlumbArcAction.DismissDeleteAccountReauth,
            -> accountDelegate.handle(action)
        }
    }

    private fun handleLevelAction(action: PlumbArcAction) {
        when (action) {
            is PlumbArcAction.SelectMode -> viewModelScope.launch { preferencesRepository.setLevelMode(action.mode) }
            is PlumbArcAction.SelectUnit -> {
                heldReading.value = null
                viewModelScope.launch { preferencesRepository.setSelectedUnit(action.unit) }
            }
            PlumbArcAction.ToggleHold -> {
                heldReading.value = if (heldReading.value == null) uiState.value.reading.copy(isHeld = true) else null
            }
            PlumbArcAction.ToggleTare -> toggleTare()
            PlumbArcAction.CaptureTwoPointCalibration -> handleTwoPointCalibration()
            PlumbArcAction.ResetCalibration -> {
                calibrationStepASample = null
                localState.update { it.copy(calibrationStepPending = false) }
                viewModelScope.launch { preferencesRepository.setCalibration(CalibrationOffset()) }
                postStatus("Calibration reset to factory 0.0°.")
            }
            PlumbArcAction.DismissOnboarding -> viewModelScope.launch { preferencesRepository.dismissOnboarding() }
            is PlumbArcAction.SetSimulationMode ->
                viewModelScope.launch { preferencesRepository.setSimulationMode(action.enabled) }
            is PlumbArcAction.SetSimulatedAngles ->
                viewModelScope.launch { preferencesRepository.setSimulatedAngles(action.rollDeg, action.pitchDeg) }
            else -> Unit
        }
    }

    private fun toggleTare() {
        val current = tareState.value
        if (current.isActive) {
            tareState.value = RelativeTare(isActive = false)
            postStatus("Relative zero cleared.")
        } else {
            val reading = uiState.value.reading
            tareState.value =
                RelativeTare(
                    rollZeroDeg = reading.calibratedRollDeg,
                    pitchZeroDeg = reading.calibratedPitchDeg,
                    isActive = true,
                )
            postStatus("Relative zero (Tare) locked at ${reading.formattedPrimary}.")
        }
    }

    private fun handleTwoPointCalibration() {
        val sample = latestSample.value
        val stepA = calibrationStepASample
        if (stepA == null) {
            calibrationStepASample = sample
            localState.update { it.copy(calibrationStepPending = true) }
            postStatus("Step 1/2 captured. Rotate phone 180° on the same surface and tap Calibrate again.")
        } else {
            val offset = SlopeMathEngine.computeTwoPointCalibration(stepA, sample)
            calibrationStepASample = null
            localState.update { it.copy(calibrationStepPending = false) }
            viewModelScope.launch { preferencesRepository.setCalibration(offset) }
            postStatus("2-point calibration saved.")
        }
    }

    private fun handleCarpentryAction(action: PlumbArcAction) {
        when (action) {
            is PlumbArcAction.SetMiterMode ->
                localState.update {
                    val updated = it.miterInput.copy(mode = action.mode)
                    it.copy(miterInput = updated, miterResult = CarpentryMathEngine.calculateMiter(updated))
                }
            is PlumbArcAction.UpdateWallCorner ->
                localState.update {
                    val updated = it.miterInput.copy(wallCornerDeg = action.deg)
                    it.copy(miterInput = updated, miterResult = CarpentryMathEngine.calculateMiter(updated))
                }
            is PlumbArcAction.UpdateSpringAngle ->
                localState.update {
                    val updated = it.miterInput.copy(springAngleDeg = action.deg)
                    it.copy(miterInput = updated, miterResult = CarpentryMathEngine.calculateMiter(updated))
                }
            is PlumbArcAction.SetStairRampMode -> localState.update { it.copy(stairRampMode = action.mode) }
            is PlumbArcAction.UpdateStairRise ->
                localState.update {
                    val updated = it.stairInput.copy(totalRiseIn = action.inches)
                    it.copy(stairInput = updated, stairResult = CarpentryMathEngine.calculateStairStringer(updated))
                }
            is PlumbArcAction.UpdateStairTread ->
                localState.update {
                    val updated = it.stairInput.copy(desiredTreadRunIn = action.inches)
                    it.copy(stairInput = updated, stairResult = CarpentryMathEngine.calculateStairStringer(updated))
                }
            is PlumbArcAction.UpdateRampRise ->
                localState.update {
                    val updated = it.rampInput.copy(totalRiseIn = action.inches)
                    it.copy(rampInput = updated, rampResult = CarpentryMathEngine.calculateAdaRamp(updated))
                }
            is PlumbArcAction.UpdateRampRatio ->
                localState.update {
                    val updated = it.rampInput.copy(targetRatioRunPerRise = action.ratio)
                    it.copy(rampInput = updated, rampResult = CarpentryMathEngine.calculateAdaRamp(updated))
                }
            is PlumbArcAction.UpdateAdvisorQuestion -> localState.update { it.copy(advisorQuestion = action.text) }
            is PlumbArcAction.RunAiAdvisor -> runAdvisor(action.queryType)
            else -> Unit
        }
    }

    private fun runAdvisor(queryType: AdvisorQueryType) {
        val current = uiState.value
        val request =
            AdvisorRequest(
                queryType = queryType,
                summaryContext =
                "${current.miterResult.summary} | Stair: ${current.stairResult.riserCount} risers @ " +
                    "${current.stairResult.pitchDeg}° | Ramp: 1:${current.rampResult.slopeRatio}",
                userQuestion = current.advisorQuestion,
                miterResult = current.miterResult,
                stairResult = current.stairResult,
                rampResult = current.rampResult,
            )
        localState.update { it.copy(advisorLoading = true) }
        viewModelScope.launch {
            val response = aiAdvisorRepository.advise(request)
            localState.update { it.copy(advisorLoading = false, advisorResponse = response) }
        }
    }

    private fun handleLogbookAndExportAction(action: PlumbArcAction) {
        when (action) {
            is PlumbArcAction.SaveCurrentReading -> {
                val reading = uiState.value.reading
                val entity =
                    SurfaceLogEntity(
                        title = action.title.ifBlank { "Surface Measurement" },
                        projectTag = action.projectTag.ifBlank { "General" },
                        rollDeg = reading.effectiveRollDeg,
                        pitchDeg = reading.effectivePitchDeg,
                        activeAngleDeg = reading.activeAngleDeg,
                        unitName = reading.unit.name,
                        notes = action.notes.trim(),
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                viewModelScope.launch {
                    surfaceLogDao.insert(entity)
                    postStatus("Logged \"${entity.title}\" (${reading.formattedPrimary}).")
                }
            }
            is PlumbArcAction.DeleteLog -> {
                viewModelScope.launch {
                    surfaceLogDao.deleteById(action.id)
                    postStatus("Measurement removed.")
                }
            }
            is PlumbArcAction.SelectLogTag -> localState.update { it.copy(selectedLogTag = action.tag) }
            PlumbArcAction.ExportPdf -> runExport(ExportKind.PDF)
            PlumbArcAction.ExportPng -> runExport(ExportKind.PNG)
            PlumbArcAction.ExportLocalBackup -> runExport(ExportKind.JSON_BACKUP)
            PlumbArcAction.ClearExportCache ->
                viewModelScope.launch {
                    val count = specSheetExporter.clearExportCache()
                    postStatus(
                        if (count == 0) {
                            "Export cache is already clean."
                        } else {
                            "Cleared $count cached export file(s)."
                        },
                    )
                }
            PlumbArcAction.ClearLatestExport -> localState.update { it.copy(latestExportResult = null) }
            else -> Unit
        }
    }

    private fun runExport(kind: ExportKind) {
        val state = uiState.value
        viewModelScope.launch {
            val result =
                when (kind) {
                    ExportKind.PDF -> specSheetExporter.exportPdf(state.logs, state.miterResult, state.stairResult)
                    ExportKind.PNG -> specSheetExporter.exportPng(state.logs, state.miterResult, state.stairResult)
                    ExportKind.JSON_BACKUP -> specSheetExporter.exportLocalBackupJson(state.logs, state.preferences)
                }
            result
                .onSuccess { exported ->
                    localState.update { it.copy(latestExportResult = exported, statusMessage = exported.summary) }
                }.onFailure { postStatus("Export failed: ${it.message ?: "unknown error"}") }
        }
    }

    private fun handleSettingsAction(action: PlumbArcAction) {
        when (action) {
            is PlumbArcAction.SetHapticDetents ->
                viewModelScope.launch { preferencesRepository.setHapticDetentsEnabled(action.enabled) }
            is PlumbArcAction.SetAudioTone ->
                viewModelScope.launch { preferencesRepository.setAudioToneEnabled(action.enabled) }
            is PlumbArcAction.SetThemeMode ->
                viewModelScope.launch { preferencesRepository.setThemeMode(action.mode) }
            is PlumbArcAction.SetDynamicColor ->
                viewModelScope.launch { preferencesRepository.setDynamicColorEnabled(action.enabled) }
            is PlumbArcAction.SetPreviewTier ->
                viewModelScope.launch {
                    entitlementRepository.setPreviewTier(action.tier)
                    postStatus("Switched plan to ${action.tier.name}.")
                }
            PlumbArcAction.RefreshEntitlements ->
                viewModelScope.launch {
                    entitlementRepository.refreshEntitlements()
                    val currentTier = entitlementRepository.tier.value
                    postStatus(
                        when {
                            currentTier == AppTier.PRO -> "PlumbArc Pro is active."
                            DistributionInfo.IS_FOSS -> "FOSS edition verified — all offline tools ready."
                            else -> "Checked Google Play — no active subscription found."
                        },
                    )
                }
            PlumbArcAction.ClearStatusMessage -> localState.update { it.copy(statusMessage = null) }
            else -> Unit
        }
    }

    private fun postStatus(message: String) {
        localState.update { it.copy(statusMessage = message, latestExportResult = null) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PlumbArcViewModel(
                PlumbArcDependencies(
                    preferencesRepository = container.preferencesRepository,
                    entitlementRepository = container.entitlementRepository,
                    accountAuthRepository = container.accountAuthRepository,
                    cloudSyncRepository = container.cloudSyncRepository,
                    aiAdvisorRepository = container.aiAdvisorRepository,
                    surfaceLogDao = container.surfaceLogDao,
                    tiltSensorRepository = container.tiltSensorRepository,
                    specSheetExporter = container.specSheetExporter,
                ),
            ) as T
        }
    }
}
