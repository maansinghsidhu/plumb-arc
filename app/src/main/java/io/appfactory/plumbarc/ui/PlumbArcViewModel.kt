package io.appfactory.plumbarc.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.plumbarc.AppContainer
import io.appfactory.plumbarc.R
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
import io.appfactory.plumbarc.domain.model.MiterInput
import io.appfactory.plumbarc.domain.model.MiterMode
import io.appfactory.plumbarc.domain.model.RampInput
import io.appfactory.plumbarc.domain.model.RelativeTare
import io.appfactory.plumbarc.domain.model.StairInput
import io.appfactory.plumbarc.domain.model.StairRampMode
import io.appfactory.plumbarc.domain.model.TiltSample
import io.appfactory.plumbarc.domain.model.TiltSource
import io.appfactory.plumbarc.platform.AccountAuthRepository
import io.appfactory.plumbarc.platform.AccountState
import io.appfactory.plumbarc.platform.AiAdvisorRepository
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.BillingCatalogState
import io.appfactory.plumbarc.platform.BillingPlanOption
import io.appfactory.plumbarc.platform.CloudSyncRepository
import io.appfactory.plumbarc.platform.CloudSyncState
import io.appfactory.plumbarc.platform.DistributionInfo
import io.appfactory.plumbarc.platform.EntitlementRepository
import io.appfactory.plumbarc.platform.EntitlementSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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

private data class EntitlementStateSnapshot(
    val tier: AppTier,
    val source: EntitlementSource,
    val selectedPlan: BillingPlanOption,
    val catalog: BillingCatalogState,
)

class PlumbArcViewModel(
    private val deps: PlumbArcDependencies,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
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
            restoreInitialUiState(
                savedStateHandle = savedStateHandle,
                hasHardwareSensor = tiltSensorRepository.hasHardwareSensor,
                isBillingLive = entitlementRepository.isBillingLive,
                supportsCloudAccount = accountAuthRepository.supportsCloudAccount,
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
            ),
        )
    private val latestSample = MutableStateFlow(TiltSample())
    private val tareState = MutableStateFlow(restoreTareState(savedStateHandle))
    private val heldReading = MutableStateFlow(restoreHeldReading(savedStateHandle))
    private var calibrationStepASample: TiltSample? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val hardwareSampleFlow: Flow<TiltSample> =
        combine(
            preferencesRepository.preferences.map { it.simulationModeEnabled }.distinctUntilChanged(),
            heldReading.map { it != null }.distinctUntilChanged(),
        ) { simEnabled, isHeld ->
            simEnabled || isHeld
        }.distinctUntilChanged()
            .flatMapLatest { paused ->
                if (paused) {
                    flowOf(latestSample.value)
                } else {
                    tiltSensorRepository.observeHardwareTilt()
                }
            }

    private val accountDelegate =
        PlumbArcAccountDelegate(
            scope = viewModelScope,
            accountAuthRepository = accountAuthRepository,
            cloudSyncRepository = cloudSyncRepository,
            localState = localState,
            stateProvider = { uiState.value },
            postStatus = ::postStatus,
        )

    private val entitlementFlow =
        combine(
            entitlementRepository.tier,
            entitlementRepository.source,
            entitlementRepository.selectedPlan,
            entitlementRepository.billingCatalog,
        ) { tier, source, selectedPlan, catalog ->
            EntitlementStateSnapshot(tier, source, selectedPlan, catalog)
        }

    val uiState: StateFlow<PlumbArcUiState> =
        combine(
            preferencesRepository.preferences,
            hardwareSampleFlow,
            entitlementFlow,
            accountAuthRepository.accountState,
            cloudSyncRepository.syncState,
            surfaceLogDao.observeAll(),
            localState,
            tareState,
            heldReading,
        ) { values ->
            val prefs = values[0] as UserPreferences
            val hwSample = values[1] as TiltSample
            val entitlement = values[2] as EntitlementStateSnapshot
            val account = values[3] as AccountState
            val syncState = values[4] as CloudSyncState

            @Suppress("UNCHECKED_CAST")
            val logs = values[5] as List<SurfaceLogEntity>
            val state = values[6] as PlumbArcUiState
            val tare = values[7] as RelativeTare
            val held = values[8] as LevelReading?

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
                tier = entitlement.tier,
                entitlementSource = entitlement.source,
                selectedBillingPlan = entitlement.selectedPlan,
                billingCatalog = entitlement.catalog,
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
            localState.value.copy(
                reading =
                heldReading.value?.copy(isHeld = true, isTareActive = tareState.value.isActive)
                    ?: SlopeMathEngine.buildReading(
                        sample = latestSample.value,
                        mode = localState.value.preferences.levelMode,
                        unit = localState.value.preferences.selectedUnit,
                        calibration = localState.value.preferences.calibration,
                        tare = tareState.value,
                    ),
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
            is PlumbArcAction.SelectPlan,
            is PlumbArcAction.PurchasePlan,
            PlumbArcAction.SilentRefreshEntitlements,
            PlumbArcAction.RefreshEntitlements,
            is PlumbArcAction.ShowStatusMessage,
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
                persistHeldReading(savedStateHandle, null)
                viewModelScope.launch { preferencesRepository.setSelectedUnit(action.unit) }
            }
            PlumbArcAction.ToggleHold -> {
                val nextHeld =
                    if (heldReading.value == null) {
                        uiState.value.reading.copy(isHeld = true, isTareActive = tareState.value.isActive)
                    } else {
                        null
                    }
                heldReading.value = nextHeld
                persistHeldReading(savedStateHandle, nextHeld)
            }
            PlumbArcAction.ToggleTare -> toggleTare()
            PlumbArcAction.CaptureTwoPointCalibration -> handleTwoPointCalibration()
            PlumbArcAction.ResetCalibration -> {
                calibrationStepASample = null
                localState.update { it.copy(calibrationStepPending = false) }
                viewModelScope.launch { preferencesRepository.setCalibration(CalibrationOffset()) }
                postStatus(
                    message = "Calibration reset to factory 0.0°.",
                    uiText = UiText.Resource(R.string.status_calibration_reset),
                )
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
            val cleared = RelativeTare(isActive = false)
            tareState.value = cleared
            persistTareState(savedStateHandle, cleared)
            postStatus(
                message = "Relative zero cleared.",
                uiText = UiText.Resource(R.string.status_tare_cleared),
            )
        } else {
            val reading = uiState.value.reading
            val locked =
                RelativeTare(
                    rollZeroDeg = reading.calibratedRollDeg,
                    pitchZeroDeg = reading.calibratedPitchDeg,
                    isActive = true,
                )
            tareState.value = locked
            persistTareState(savedStateHandle, locked)
            postStatus(
                message = "Relative zero (Tare) locked at ${reading.formattedPrimary}.",
                uiText = UiText.Resource(R.string.status_tare_locked, reading.formattedPrimary),
            )
        }
    }

    private fun handleTwoPointCalibration() {
        val sample = latestSample.value
        val stepA = calibrationStepASample
        if (stepA == null) {
            calibrationStepASample = sample
            localState.update { it.copy(calibrationStepPending = true) }
            postStatus(
                message = "Step 1/2 captured. Rotate phone 180° on the same surface and tap Calibrate again.",
                uiText = UiText.Resource(R.string.status_cal_step1),
            )
        } else {
            val offset = SlopeMathEngine.computeTwoPointCalibration(stepA, sample)
            calibrationStepASample = null
            localState.update { it.copy(calibrationStepPending = false) }
            viewModelScope.launch { preferencesRepository.setCalibration(offset) }
            postStatus(
                message = "2-point calibration saved.",
                uiText = UiText.Resource(R.string.status_cal_saved),
            )
        }
    }

    private fun handleCarpentryAction(action: PlumbArcAction) {
        when (action) {
            is PlumbArcAction.SetMiterMode -> {
                savedStateHandle[KEY_MITER_MODE] = action.mode.name
                localState.update {
                    val updated = it.miterInput.copy(mode = action.mode)
                    it.copy(miterInput = updated, miterResult = CarpentryMathEngine.calculateMiter(updated))
                }
            }
            is PlumbArcAction.UpdateWallCorner -> {
                savedStateHandle[KEY_MITER_CORNER] = action.deg
                localState.update {
                    val updated = it.miterInput.copy(wallCornerDeg = action.deg)
                    it.copy(miterInput = updated, miterResult = CarpentryMathEngine.calculateMiter(updated))
                }
            }
            is PlumbArcAction.UpdateSpringAngle -> {
                savedStateHandle[KEY_MITER_SPRING] = action.deg
                localState.update {
                    val updated = it.miterInput.copy(springAngleDeg = action.deg)
                    it.copy(miterInput = updated, miterResult = CarpentryMathEngine.calculateMiter(updated))
                }
            }
            is PlumbArcAction.SetStairRampMode -> {
                savedStateHandle[KEY_STAIR_RAMP_MODE] = action.mode.name
                localState.update { it.copy(stairRampMode = action.mode) }
            }
            is PlumbArcAction.UpdateStairRise -> {
                savedStateHandle[KEY_STAIR_RISE] = action.inches
                localState.update {
                    val updated = it.stairInput.copy(totalRiseIn = action.inches)
                    it.copy(stairInput = updated, stairResult = CarpentryMathEngine.calculateStairStringer(updated))
                }
            }
            is PlumbArcAction.UpdateStairTread -> {
                savedStateHandle[KEY_STAIR_TREAD] = action.inches
                localState.update {
                    val updated = it.stairInput.copy(desiredTreadRunIn = action.inches)
                    it.copy(stairInput = updated, stairResult = CarpentryMathEngine.calculateStairStringer(updated))
                }
            }
            is PlumbArcAction.UpdateRampRise -> {
                savedStateHandle[KEY_RAMP_RISE] = action.inches
                localState.update {
                    val updated = it.rampInput.copy(totalRiseIn = action.inches)
                    it.copy(rampInput = updated, rampResult = CarpentryMathEngine.calculateAdaRamp(updated))
                }
            }
            is PlumbArcAction.UpdateRampRatio -> {
                savedStateHandle[KEY_RAMP_RATIO] = action.ratio
                localState.update {
                    val updated = it.rampInput.copy(targetRatioRunPerRise = action.ratio)
                    it.copy(rampInput = updated, rampResult = CarpentryMathEngine.calculateAdaRamp(updated))
                }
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
                    postStatus(
                        message = "Logged \"${entity.title}\" (${reading.formattedPrimary}).",
                        uiText = UiText.Resource(R.string.status_log_saved, entity.title, reading.formattedPrimary),
                    )
                }
            }
            is PlumbArcAction.DeleteLog -> {
                viewModelScope.launch {
                    surfaceLogDao.deleteById(action.id)
                    postStatus(
                        message = "Measurement removed.",
                        uiText = UiText.Resource(R.string.status_log_deleted),
                    )
                }
            }
            is PlumbArcAction.SelectLogTag -> {
                savedStateHandle[KEY_SELECTED_LOG_TAG] = action.tag
                localState.update { it.copy(selectedLogTag = action.tag) }
            }
            PlumbArcAction.ExportPdf -> runExport(ExportKind.PDF)
            PlumbArcAction.ExportPng -> runExport(ExportKind.PNG)
            PlumbArcAction.ExportLocalBackup -> runExport(ExportKind.JSON_BACKUP)
            PlumbArcAction.ClearExportCache ->
                viewModelScope.launch {
                    val count = specSheetExporter.clearExportCache()
                    if (count == 0) {
                        postStatus(
                            message = "Export cache is already clean.",
                            uiText = UiText.Resource(R.string.status_cache_clean),
                        )
                    } else {
                        postStatus(
                            message = "Cleared $count cached export file(s).",
                            uiText = UiText.Resource(R.string.status_cache_cleared, count),
                        )
                    }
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
                    localState.update {
                        it.copy(
                            latestExportResult = exported,
                            statusMessage = exported.summary,
                            statusUiText = exported.summaryUiText,
                        )
                    }
                }.onFailure { err ->
                    val reason = err.message ?: "unknown error"
                    postStatus(
                        message = "Export failed: $reason",
                        uiText = UiText.Resource(R.string.status_export_failed, reason),
                    )
                }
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
                    postStatus(
                        message = "Switched plan to ${action.tier.name}.",
                        uiText = UiText.Resource(R.string.status_plan_switched, action.tier.name),
                    )
                }
            is PlumbArcAction.SelectPlan ->
                viewModelScope.launch { entitlementRepository.selectPlan(action.plan) }
            is PlumbArcAction.PurchasePlan ->
                handlePurchasePlan(
                    scope = viewModelScope,
                    entitlementRepository = entitlementRepository,
                    action = action,
                    onStatus = ::postStatus,
                )
            PlumbArcAction.SilentRefreshEntitlements ->
                viewModelScope.launch { entitlementRepository.refreshEntitlements() }
            PlumbArcAction.RefreshEntitlements ->
                handleRefreshEntitlements(
                    scope = viewModelScope,
                    entitlementRepository = entitlementRepository,
                    onStatus = ::postStatus,
                )
            is PlumbArcAction.ShowStatusMessage -> postStatus(action.message)
            PlumbArcAction.ClearStatusMessage ->
                localState.update { it.copy(statusMessage = null, statusUiText = null) }
            else -> Unit
        }
    }

    private fun postStatus(message: String, uiText: UiText? = null) {
        localState.update {
            it.copy(
                statusMessage = message,
                statusUiText = uiText ?: UiText.Dynamic(message),
                latestExportResult = null,
            )
        }
    }

    companion object {
        internal const val KEY_TARE_ROLL = "tare_roll_zero"
        internal const val KEY_TARE_PITCH = "tare_pitch_zero"
        internal const val KEY_TARE_ACTIVE = "tare_is_active"
        internal const val KEY_HELD_READING = "held_reading_json"
        internal const val KEY_MITER_CORNER = "miter_wall_corner"
        internal const val KEY_MITER_SPRING = "miter_spring_angle"
        internal const val KEY_MITER_MODE = "miter_mode"
        internal const val KEY_STAIR_RAMP_MODE = "stair_ramp_mode"
        internal const val KEY_STAIR_RISE = "stair_total_rise"
        internal const val KEY_STAIR_TREAD = "stair_tread_run"
        internal const val KEY_STAIR_MAX_RISER = "stair_max_riser"
        internal const val KEY_RAMP_RISE = "ramp_total_rise"
        internal const val KEY_RAMP_RATIO = "ramp_ratio"
        internal const val KEY_SELECTED_LOG_TAG = "selected_log_tag"

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            private fun createDependencies() = PlumbArcDependencies(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
                cloudSyncRepository = container.cloudSyncRepository,
                aiAdvisorRepository = container.aiAdvisorRepository,
                surfaceLogDao = container.surfaceLogDao,
                tiltSensorRepository = container.tiltSensorRepository,
                specSheetExporter = container.specSheetExporter,
            )

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PlumbArcViewModel(
                deps = createDependencies(),
                savedStateHandle = SavedStateHandle(),
            ) as T

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T = PlumbArcViewModel(
                deps = createDependencies(),
                savedStateHandle = extras.createSavedStateHandle(),
            ) as T
        }
    }
}

private fun handlePurchasePlan(
    scope: CoroutineScope,
    entitlementRepository: EntitlementRepository,
    action: PlumbArcAction.PurchasePlan,
    onStatus: (String, UiText?) -> Unit,
) {
    scope.launch {
        val result = entitlementRepository.purchaseOrPreviewUpgrade(action.plan, action.activity)
        result.fold(
            onSuccess = { newTier ->
                if (newTier == AppTier.PRO) {
                    onStatus("PlumbArc Pro is active.", UiText.Resource(R.string.status_pro_active))
                }
            },
            onFailure = { err ->
                val msg = err.message
                if (!msg.isNullOrBlank()) {
                    onStatus(msg, null)
                }
            },
        )
    }
}

private fun handleRefreshEntitlements(
    scope: CoroutineScope,
    entitlementRepository: EntitlementRepository,
    onStatus: (String, UiText?) -> Unit,
) {
    scope.launch {
        val result = entitlementRepository.restorePurchases()
        result.onFailure { err ->
            val msg = err.message
            if (!msg.isNullOrBlank()) {
                onStatus(msg, null)
                return@launch
            }
        }
        val currentTier = entitlementRepository.tier.value
        when {
            currentTier == AppTier.PRO ->
                onStatus("PlumbArc Pro is active.", UiText.Resource(R.string.status_pro_active))
            DistributionInfo.IS_FOSS ->
                onStatus(
                    "FOSS edition verified — all offline tools ready.",
                    UiText.Resource(R.string.status_foss_verified),
                )
            else ->
                onStatus(
                    "Checked Google Play — no active subscription found.",
                    UiText.Resource(R.string.status_play_no_sub),
                )
        }
    }
}

private fun restoreInitialUiState(
    savedStateHandle: SavedStateHandle,
    hasHardwareSensor: Boolean,
    isBillingLive: Boolean,
    supportsCloudAccount: Boolean,
    isFirebaseConfigured: Boolean,
): PlumbArcUiState {
    val miterInput =
        MiterInput(
            wallCornerDeg = savedStateHandle[PlumbArcViewModel.KEY_MITER_CORNER] ?: 90.0,
            springAngleDeg = savedStateHandle[PlumbArcViewModel.KEY_MITER_SPRING] ?: 38.0,
            mode =
            runCatching {
                MiterMode.valueOf(
                    savedStateHandle[PlumbArcViewModel.KEY_MITER_MODE] ?: MiterMode.COMPOUND_CROWN.name,
                )
            }.getOrDefault(MiterMode.COMPOUND_CROWN),
        )
    val stairRampMode =
        runCatching {
            StairRampMode.valueOf(
                savedStateHandle[PlumbArcViewModel.KEY_STAIR_RAMP_MODE] ?: StairRampMode.STAIR_STRINGER.name,
            )
        }.getOrDefault(StairRampMode.STAIR_STRINGER)
    val stairInput =
        StairInput(
            totalRiseIn = savedStateHandle[PlumbArcViewModel.KEY_STAIR_RISE] ?: 108.0,
            desiredTreadRunIn = savedStateHandle[PlumbArcViewModel.KEY_STAIR_TREAD] ?: 10.5,
            maxRiserIn = savedStateHandle[PlumbArcViewModel.KEY_STAIR_MAX_RISER] ?: 7.75,
        )
    val rampInput =
        RampInput(
            totalRiseIn = savedStateHandle[PlumbArcViewModel.KEY_RAMP_RISE] ?: 24.0,
            targetRatioRunPerRise = savedStateHandle[PlumbArcViewModel.KEY_RAMP_RATIO] ?: 12.0,
        )
    val selectedTag = savedStateHandle[PlumbArcViewModel.KEY_SELECTED_LOG_TAG] ?: "All"

    return PlumbArcUiState(
        hasHardwareSensor = hasHardwareSensor,
        isBillingLive = isBillingLive,
        supportsCloudAccount = supportsCloudAccount,
        isFirebaseConfigured = isFirebaseConfigured,
        miterInput = miterInput,
        miterResult = CarpentryMathEngine.calculateMiter(miterInput),
        stairRampMode = stairRampMode,
        stairInput = stairInput,
        stairResult = CarpentryMathEngine.calculateStairStringer(stairInput),
        rampInput = rampInput,
        rampResult = CarpentryMathEngine.calculateAdaRamp(rampInput),
        selectedLogTag = selectedTag,
    )
}

private fun restoreTareState(savedStateHandle: SavedStateHandle): RelativeTare = RelativeTare(
    rollZeroDeg = savedStateHandle[PlumbArcViewModel.KEY_TARE_ROLL] ?: 0.0,
    pitchZeroDeg = savedStateHandle[PlumbArcViewModel.KEY_TARE_PITCH] ?: 0.0,
    isActive = savedStateHandle[PlumbArcViewModel.KEY_TARE_ACTIVE] ?: false,
)

private fun restoreHeldReading(savedStateHandle: SavedStateHandle): LevelReading? {
    val raw = savedStateHandle.get<String>(PlumbArcViewModel.KEY_HELD_READING)
    return raw?.let { encoded -> runCatching { Json.decodeFromString<LevelReading>(encoded) }.getOrNull() }
}

private fun persistTareState(savedStateHandle: SavedStateHandle, tare: RelativeTare) {
    savedStateHandle[PlumbArcViewModel.KEY_TARE_ROLL] = tare.rollZeroDeg
    savedStateHandle[PlumbArcViewModel.KEY_TARE_PITCH] = tare.pitchZeroDeg
    savedStateHandle[PlumbArcViewModel.KEY_TARE_ACTIVE] = tare.isActive
}

private fun persistHeldReading(savedStateHandle: SavedStateHandle, reading: LevelReading?) {
    savedStateHandle[PlumbArcViewModel.KEY_HELD_READING] = reading?.let { Json.encodeToString(it) }
}
