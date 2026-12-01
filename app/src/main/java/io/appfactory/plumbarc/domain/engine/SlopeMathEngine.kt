package io.appfactory.plumbarc.domain.engine

import io.appfactory.plumbarc.domain.model.CalibrationOffset
import io.appfactory.plumbarc.domain.model.DetentState
import io.appfactory.plumbarc.domain.model.LevelMode
import io.appfactory.plumbarc.domain.model.LevelReading
import io.appfactory.plumbarc.domain.model.RelativeTare
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.domain.model.TiltSample
import io.appfactory.plumbarc.domain.model.TiltSource
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tan

object SlopeMathEngine {
    private const val MAX_TAN_ANGLE_DEG = 89.5
    private const val ROOF_PITCH_RUN = 12.0
    private const val MM_PER_METER_SCALE = 1000.0
    private const val PERCENT_SCALE = 100.0
    private const val DEFAULT_DETENT_TOLERANCE_DEG = 0.3
    private val CARDINAL_DETENTS = listOf(-90, -45, 0, 45, 90)

    fun sanitizeAngle(angleDeg: Double): Double =
        if (angleDeg.isNaN() || angleDeg.isInfinite()) {
            0.0
        } else {
            angleDeg.coerceIn(-180.0, 180.0)
        }

    fun applyLowPassFilter(
        previous: TiltSample,
        current: TiltSample,
        alpha: Double = 0.22,
    ): TiltSample {
        val clampedAlpha = alpha.coerceIn(0.05, 1.0)
        val filteredRoll = previous.rollDeg + clampedAlpha * (sanitizeAngle(current.rollDeg) - previous.rollDeg)
        val filteredPitch = previous.pitchDeg + clampedAlpha * (sanitizeAngle(current.pitchDeg) - previous.pitchDeg)
        return TiltSample(
            rollDeg = filteredRoll,
            pitchDeg = filteredPitch,
            source = current.source,
        )
    }

    /**
     * 2-point surface calibration: user places device in orientation A, then rotates 180° on the
     * exact same surface for orientation B. Averaging A and B cancels the surface slope and
     * isolates the true zero bias of the accelerometer/IMU.
     */
    fun computeTwoPointCalibration(
        firstReading: TiltSample,
        reversedReading: TiltSample,
    ): CalibrationOffset {
        val rollOffset = (sanitizeAngle(firstReading.rollDeg) + sanitizeAngle(reversedReading.rollDeg)) / 2.0
        val pitchOffset = (sanitizeAngle(firstReading.pitchDeg) + sanitizeAngle(reversedReading.pitchDeg)) / 2.0
        return CalibrationOffset(
            rollOffsetDeg = rollOffset,
            pitchOffsetDeg = pitchOffset,
            isTwoPointCalibrated = true,
        )
    }

    fun computeSinglePointCalibration(sample: TiltSample): CalibrationOffset =
        CalibrationOffset(
            rollOffsetDeg = sanitizeAngle(sample.rollDeg),
            pitchOffsetDeg = sanitizeAngle(sample.pitchDeg),
            isTwoPointCalibrated = false,
        )

    fun activeAngleForMode(
        mode: LevelMode,
        rollDeg: Double,
        pitchDeg: Double,
    ): Double =
        when (mode) {
            LevelMode.HORIZONTAL -> rollDeg
            LevelMode.VERTICAL -> pitchDeg
            LevelMode.BULLSEYE -> min(90.0, hypot(rollDeg, pitchDeg))
        }

    fun convertDegreesToUnit(
        angleDeg: Double,
        unit: SlopeUnit,
    ): Double {
        val safeAngle = sanitizeAngle(angleDeg)
        val clampedForTan = safeAngle.coerceIn(-MAX_TAN_ANGLE_DEG, MAX_TAN_ANGLE_DEG)
        val radians = clampedForTan * PI / 180.0
        val slope = tan(radians)
        return when (unit) {
            SlopeUnit.DEGREES -> safeAngle
            SlopeUnit.PERCENT_GRADE -> slope * PERCENT_SCALE
            SlopeUnit.ROOF_PITCH -> abs(slope) * ROOF_PITCH_RUN
            SlopeUnit.MM_PER_METER -> slope * MM_PER_METER_SCALE
        }
    }

    fun formatReading(
        angleDeg: Double,
        unit: SlopeUnit,
    ): String {
        val value = convertDegreesToUnit(angleDeg, unit)
        val normalized = if (abs(value) < 0.05) 0.0 else value
        return when (unit) {
            SlopeUnit.DEGREES -> String.format(Locale.US, "%.1f°", normalized)
            SlopeUnit.PERCENT_GRADE -> String.format(Locale.US, "%.1f%%", normalized)
            SlopeUnit.ROOF_PITCH -> String.format(Locale.US, "%.1f:12", abs(normalized))
            SlopeUnit.MM_PER_METER -> "${normalized.roundToInt()} mm/m"
        }
    }

    fun formatSecondarySummary(angleDeg: Double): String {
        val deg = formatReading(angleDeg, SlopeUnit.DEGREES)
        val pct = formatReading(angleDeg, SlopeUnit.PERCENT_GRADE)
        val pitch = formatReading(angleDeg, SlopeUnit.ROOF_PITCH)
        val mm = formatReading(angleDeg, SlopeUnit.MM_PER_METER)
        return "$deg · $pct · $pitch · $mm"
    }

    fun detectDetent(
        angleDeg: Double,
        toleranceDeg: Double = DEFAULT_DETENT_TOLERANCE_DEG,
    ): DetentState {
        val safe = sanitizeAngle(angleDeg)
        val nearest = CARDINAL_DETENTS.minByOrNull { abs(safe - it) } ?: 0
        val delta = safe - nearest
        val locked = abs(delta) <= toleranceDeg
        return DetentState(
            isLocked = locked,
            detentAngleDeg = if (locked) nearest else null,
            deltaFromDetentDeg = delta,
        )
    }

    fun buildReading(
        sample: TiltSample,
        mode: LevelMode,
        unit: SlopeUnit,
        calibration: CalibrationOffset,
        tare: RelativeTare,
        isHeld: Boolean = false,
    ): LevelReading {
        val rawRoll = sanitizeAngle(sample.rollDeg)
        val rawPitch = sanitizeAngle(sample.pitchDeg)
        val calRoll = (rawRoll - calibration.rollOffsetDeg).coerceIn(-90.0, 90.0)
        val calPitch = (rawPitch - calibration.pitchOffsetDeg).coerceIn(-90.0, 90.0)
        val effRoll = if (tare.isActive) (calRoll - tare.rollZeroDeg).coerceIn(-90.0, 90.0) else calRoll
        val effPitch = if (tare.isActive) (calPitch - tare.pitchZeroDeg).coerceIn(-90.0, 90.0) else calPitch
        val activeAngle = activeAngleForMode(mode, effRoll, effPitch)
        val detent = detectDetent(activeAngle)
        return LevelReading(
            rawRollDeg = rawRoll,
            rawPitchDeg = rawPitch,
            calibratedRollDeg = calRoll,
            calibratedPitchDeg = calPitch,
            effectiveRollDeg = effRoll,
            effectivePitchDeg = effPitch,
            activeAngleDeg = activeAngle,
            unit = unit,
            formattedPrimary = formatReading(activeAngle, unit),
            secondarySummary = formatSecondarySummary(activeAngle),
            detent = detent,
            isHeld = isHeld,
            isTareActive = tare.isActive,
            isSimulated = sample.source == TiltSource.SIMULATED,
        )
    }
}
