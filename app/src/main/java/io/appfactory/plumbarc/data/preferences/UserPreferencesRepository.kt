package io.appfactory.plumbarc.data.preferences

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.domain.engine.SlopeMathEngine
import io.appfactory.plumbarc.domain.model.CalibrationOffset
import io.appfactory.plumbarc.domain.model.LevelMode
import io.appfactory.plumbarc.domain.model.SlopeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.plumbArcPrefsDataStore by preferencesDataStore(
    name = "plumb_arc_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                LIGHT -> R.string.theme_light
                DARK -> R.string.theme_dark
            }
}

data class UserPreferences(
    val selectedUnit: SlopeUnit = SlopeUnit.DEGREES,
    val levelMode: LevelMode = LevelMode.BULLSEYE,
    val hapticDetentsEnabled: Boolean = true,
    val audioToneEnabled: Boolean = false,
    val dynamicColorEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val calibration: CalibrationOffset = CalibrationOffset(),
    val onboardingDismissed: Boolean = false,
    val simulationModeEnabled: Boolean = false,
    val simulatedRollDeg: Double = 0.0,
    val simulatedPitchDeg: Double = 0.0,
)

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.plumbArcPrefsDataStore)

    private object Keys {
        val SELECTED_UNIT = stringPreferencesKey("selected_unit")
        val LEVEL_MODE = stringPreferencesKey("level_mode")
        val HAPTIC_DETENTS = booleanPreferencesKey("haptic_detents")
        val AUDIO_TONE = booleanPreferencesKey("audio_tone")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CAL_ROLL = doublePreferencesKey("cal_roll_offset")
        val CAL_PITCH = doublePreferencesKey("cal_pitch_offset")
        val CAL_TWO_POINT = booleanPreferencesKey("cal_two_point")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
        val SIM_ENABLED = booleanPreferencesKey("sim_enabled")
        val SIM_ROLL = doublePreferencesKey("sim_roll_deg")
        val SIM_PITCH = doublePreferencesKey("sim_pitch_deg")
    }

    val preferences: Flow<UserPreferences> =
        dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }.map { prefs ->
                UserPreferences(
                    selectedUnit =
                    runCatching { SlopeUnit.valueOf(prefs[Keys.SELECTED_UNIT] ?: SlopeUnit.DEGREES.name) }
                        .getOrDefault(SlopeUnit.DEGREES),
                    levelMode =
                    runCatching { LevelMode.valueOf(prefs[Keys.LEVEL_MODE] ?: LevelMode.BULLSEYE.name) }
                        .getOrDefault(LevelMode.BULLSEYE),
                    hapticDetentsEnabled = prefs[Keys.HAPTIC_DETENTS] ?: true,
                    audioToneEnabled = prefs[Keys.AUDIO_TONE] ?: false,
                    dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
                    themeMode =
                    runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
                        .getOrDefault(ThemeMode.SYSTEM),
                    calibration =
                    CalibrationOffset(
                        rollOffsetDeg = SlopeMathEngine.sanitizeAngle(prefs[Keys.CAL_ROLL] ?: 0.0),
                        pitchOffsetDeg = SlopeMathEngine.sanitizeAngle(prefs[Keys.CAL_PITCH] ?: 0.0),
                        isTwoPointCalibrated = prefs[Keys.CAL_TWO_POINT] ?: false,
                    ),
                    onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false,
                    simulationModeEnabled = prefs[Keys.SIM_ENABLED] ?: false,
                    simulatedRollDeg = SlopeMathEngine.sanitizeAngle(prefs[Keys.SIM_ROLL] ?: 0.0).coerceIn(-90.0, 90.0),
                    simulatedPitchDeg = SlopeMathEngine.sanitizeAngle(
                        prefs[Keys.SIM_PITCH] ?: 0.0,
                    ).coerceIn(-90.0, 90.0),
                )
            }

    suspend fun setSelectedUnit(unit: SlopeUnit) {
        dataStore.edit { it[Keys.SELECTED_UNIT] = unit.name }
    }

    suspend fun setLevelMode(mode: LevelMode) {
        dataStore.edit { it[Keys.LEVEL_MODE] = mode.name }
    }

    suspend fun setHapticDetentsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTIC_DETENTS] = enabled }
    }

    suspend fun setAudioToneEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUDIO_TONE] = enabled }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCalibration(offset: CalibrationOffset) {
        dataStore.edit {
            it[Keys.CAL_ROLL] = SlopeMathEngine.sanitizeAngle(offset.rollOffsetDeg)
            it[Keys.CAL_PITCH] = SlopeMathEngine.sanitizeAngle(offset.pitchOffsetDeg)
            it[Keys.CAL_TWO_POINT] = offset.isTwoPointCalibrated
        }
    }

    suspend fun dismissOnboarding() {
        dataStore.edit { it[Keys.ONBOARDING_DISMISSED] = true }
    }

    suspend fun setSimulationMode(enabled: Boolean) {
        dataStore.edit { it[Keys.SIM_ENABLED] = enabled }
    }

    suspend fun setSimulatedAngles(rollDeg: Double, pitchDeg: Double) {
        val safeRoll = SlopeMathEngine.sanitizeAngle(rollDeg).coerceIn(-90.0, 90.0)
        val safePitch = SlopeMathEngine.sanitizeAngle(pitchDeg).coerceIn(-90.0, 90.0)
        dataStore.edit {
            it[Keys.SIM_ROLL] = safeRoll
            it[Keys.SIM_PITCH] = safePitch
        }
    }
}
