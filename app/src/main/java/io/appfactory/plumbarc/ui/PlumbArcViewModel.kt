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
import io.appfactory.plumbarc.platform.AiAdvisorRepository
import io.appfactory.plumbarc.platform.EntitlementRepository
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
    val aiAdvisorRepository: AiAdvisorRepository,
    val surfaceLogDao: SurfaceLogDao,
    val tiltSensorRepository: TiltSensorRepository,
    val specSheetExporter: SpecSheetExporter,
)

class PlumbArcViewModel(
    private val deps: PlumbArcDependencies,
) : ViewModel() {
    private val preferencesRepository = deps.preferencesRepository
    private val entitlementRepository = deps.entitlementRepository
    private val accountAuthRepository = deps.accountAuthRepository
    private val aiAdvisorRepository = deps.aiAdvisorRepository
    private val surfaceLogDao = deps.surfaceLogDao
    private val tiltSensorRepository = deps.tiltSensorRepository
    private val specSheetExporter = deps.specSheetExporter

    private val localState =
        MutableStateFlow(
            PlumbArcUiState(hasHardwareSensor = tiltSensorRepository.hasHardwareSensor),
        )
    private val latestSample = MutableStateFlow(TiltSample())
    private val tareState = MutableStateFlow(RelativeTare())
    private val heldReading = MutableStateFlow<LevelReading?>(null)
    private var calibrationStepASample: TiltSample? = null

    val uiState: StateFlow<PlumbArcUiState> =
        combine(
            preferencesRepository.preferences,
            tiltSensorRepository.observeHardwareTilt(),
            entitlementRepository.tier,
            entitlementRepository.source,
            accountAuthRepository.accountState,
            surfaceLogDao.observeAll(),
            localState,
            tareState,
            heldReading,
        ) { values ->
            val prefs = values[0] as UserPreferences
            val hwSample = values[1] as TiltSample
            val tier = values[2] as io.appfactory.plumbarc.platform.AppTier
            val source = values[3] as io.appfactory.plumbarc.platform.EntitlementSource
            val account = values[4] as io.appfactory.plumbarc.platform.AccountState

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
                tier = tier,
                entitlementSource = source,
                accountState = account,
                logs = logs,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlumbArcUiState(hasHardwareSensor = tiltSensorRepository.hasHardwareSensor),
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
            -> handleLogbookAction(action)

            is PlumbArcAction.SetHapticDetents,
            is PlumbArcAction.SetAudioTone,
            is PlumbArcAction.SetThemeMode,
            is PlumbArcAction.SetDynamicColor,
            is PlumbArcAction.SetPreviewTier,
            is PlumbArcAction.SignIn,
            PlumbArcAction.SignOut,
            PlumbArcAction.ClearStatusMessage,
            -> handleSettingsAction(action)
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
            PlumbArcAction.ToggleTare -> {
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

    private fun handleLogbookAction(action: PlumbArcAction) {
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
            PlumbArcAction.ExportPdf -> exportSpecSheet(isPdf = true)
            PlumbArcAction.ExportPng -> exportSpecSheet(isPdf = false)
            else -> Unit
        }
    }

    private fun exportSpecSheet(isPdf: Boolean) {
        val state = uiState.value
        viewModelScope.launch {
            val result =
                if (isPdf) {
                    specSheetExporter.exportPdf(state.logs, state.miterResult, state.stairResult)
                } else {
                    specSheetExporter.exportPng(state.logs, state.miterResult, state.stairResult)
                }
            result
                .onSuccess { postStatus(it.summary) }
                .onFailure { postStatus("Export failed: ${it.message ?: "unknown error"}") }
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
                    postStatus("Switched tier to ${action.tier.name}.")
                }
            is PlumbArcAction.SignIn ->
                viewModelScope.launch {
                    accountAuthRepository
                        .signIn(action.activity)
                        .onSuccess { postStatus("Signed in as ${it.displayName}.") }
                        .onFailure { postStatus("Sign-in cancelled: ${it.message ?: "unavailable"}") }
                }
            PlumbArcAction.SignOut ->
                viewModelScope.launch {
                    accountAuthRepository.signOut()
                    postStatus("Signed out.")
                }
            PlumbArcAction.ClearStatusMessage -> localState.update { it.copy(statusMessage = null) }
            else -> Unit
        }
    }

    private fun postStatus(message: String) {
        localState.update { it.copy(statusMessage = message) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PlumbArcViewModel(
                        PlumbArcDependencies(
                            preferencesRepository = container.preferencesRepository,
                            entitlementRepository = container.entitlementRepository,
                            accountAuthRepository = container.accountAuthRepository,
                            aiAdvisorRepository = container.aiAdvisorRepository,
                            surfaceLogDao = container.surfaceLogDao,
                            tiltSensorRepository = container.tiltSensorRepository,
                            specSheetExporter = container.specSheetExporter,
                        ),
                    ) as T
            }
    }
}
