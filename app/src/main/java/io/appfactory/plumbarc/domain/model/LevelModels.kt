package io.appfactory.plumbarc.domain.model

import androidx.annotation.StringRes
import io.appfactory.plumbarc.R
import kotlinx.serialization.Serializable

enum class LevelMode(val label: String, val shortLabel: String) {
    BULLSEYE("360° Bullseye", "Bullseye"),
    HORIZONTAL("Horizontal Vial", "Horizontal"),
    VERTICAL("Vertical Plumb", "Vertical"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                BULLSEYE -> R.string.level_mode_bullseye_label
                HORIZONTAL -> R.string.level_mode_horizontal_label
                VERTICAL -> R.string.level_mode_vertical_label
            }

    @get:StringRes
    val shortLabelRes: Int
        get() =
            when (this) {
                BULLSEYE -> R.string.level_mode_bullseye_short
                HORIZONTAL -> R.string.level_mode_horizontal_short
                VERTICAL -> R.string.level_mode_vertical_short
            }
}

enum class SlopeUnit(val label: String, val shortLabel: String, val symbol: String) {
    DEGREES("Degrees", "Deg", "°"),
    PERCENT_GRADE("Percent Grade", "% Grade", "%"),
    ROOF_PITCH("Roof Pitch", "Pitch", ":12"),
    MM_PER_METER("mm / Meter", "mm/m", "mm/m"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                DEGREES -> R.string.slope_unit_degrees_label
                PERCENT_GRADE -> R.string.slope_unit_percent_label
                ROOF_PITCH -> R.string.slope_unit_pitch_label
                MM_PER_METER -> R.string.slope_unit_mm_label
            }

    @get:StringRes
    val shortLabelRes: Int
        get() =
            when (this) {
                DEGREES -> R.string.slope_unit_degrees_short
                PERCENT_GRADE -> R.string.slope_unit_percent_short
                ROOF_PITCH -> R.string.slope_unit_pitch_short
                MM_PER_METER -> R.string.slope_unit_mm_short
            }
}

enum class TiltSource {
    SENSOR,
    SIMULATED,
}

data class TiltSample(
    val rollDeg: Double = 0.0,
    val pitchDeg: Double = 0.0,
    val source: TiltSource = TiltSource.SENSOR,
)

data class CalibrationOffset(
    val rollOffsetDeg: Double = 0.0,
    val pitchOffsetDeg: Double = 0.0,
    val isTwoPointCalibrated: Boolean = false,
)

data class RelativeTare(val rollZeroDeg: Double = 0.0, val pitchZeroDeg: Double = 0.0, val isActive: Boolean = false)

@Serializable
data class DetentState(
    val isLocked: Boolean = false,
    val detentAngleDeg: Int? = null,
    val deltaFromDetentDeg: Double = 0.0,
)

@Serializable
data class LevelReading(
    val rawRollDeg: Double = 0.0,
    val rawPitchDeg: Double = 0.0,
    val calibratedRollDeg: Double = 0.0,
    val calibratedPitchDeg: Double = 0.0,
    val effectiveRollDeg: Double = 0.0,
    val effectivePitchDeg: Double = 0.0,
    val activeAngleDeg: Double = 0.0,
    val unit: SlopeUnit = SlopeUnit.DEGREES,
    val formattedPrimary: String = "0.0°",
    val secondarySummary: String = "0.0% · 0.0:12 · 0 mm/m",
    val detent: DetentState = DetentState(isLocked = true, detentAngleDeg = 0, deltaFromDetentDeg = 0.0),
    val isHeld: Boolean = false,
    val isTareActive: Boolean = false,
    val isSimulated: Boolean = false,
)
