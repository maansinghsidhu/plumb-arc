package io.appfactory.plumbarc.domain.model

enum class LevelMode(
    val label: String,
    val shortLabel: String,
) {
    BULLSEYE("360° Bullseye", "Bullseye"),
    HORIZONTAL("Horizontal Vial", "Horizontal"),
    VERTICAL("Vertical Plumb", "Vertical"),
}

enum class SlopeUnit(
    val label: String,
    val shortLabel: String,
    val symbol: String,
) {
    DEGREES("Degrees", "Deg", "°"),
    PERCENT_GRADE("Percent Grade", "% Grade", "%"),
    ROOF_PITCH("Roof Pitch", "Pitch", ":12"),
    MM_PER_METER("mm / Meter", "mm/m", "mm/m"),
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

data class RelativeTare(
    val rollZeroDeg: Double = 0.0,
    val pitchZeroDeg: Double = 0.0,
    val isActive: Boolean = false,
)

data class DetentState(
    val isLocked: Boolean = false,
    val detentAngleDeg: Int? = null,
    val deltaFromDetentDeg: Double = 0.0,
)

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
