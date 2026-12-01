package io.appfactory.plumbarc.domain

import io.appfactory.plumbarc.domain.engine.SlopeMathEngine
import io.appfactory.plumbarc.domain.model.CalibrationOffset
import io.appfactory.plumbarc.domain.model.LevelMode
import io.appfactory.plumbarc.domain.model.RelativeTare
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.domain.model.TiltSample
import io.appfactory.plumbarc.domain.model.TiltSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SlopeMathEngineTest {
    @Test
    fun applyLowPassFilterSmoothsAndSanitizesNonFiniteValues() {
        val previous = TiltSample(rollDeg = 0.0, pitchDeg = 0.0, source = TiltSource.SENSOR)
        val current = TiltSample(rollDeg = 10.0, pitchDeg = -20.0, source = TiltSource.SIMULATED)

        val smoothed = SlopeMathEngine.applyLowPassFilter(previous = previous, current = current)
        assertEquals(2.2, smoothed.rollDeg, 1e-6)
        assertEquals(-4.4, smoothed.pitchDeg, 1e-6)
        assertEquals(TiltSource.SIMULATED, smoothed.source)

        val nonFiniteCurrent =
            TiltSample(
                rollDeg = Double.NaN,
                pitchDeg = Double.POSITIVE_INFINITY,
                source = TiltSource.SENSOR,
            )
        val sanitized =
            SlopeMathEngine.applyLowPassFilter(
                previous = TiltSample(rollDeg = 10.0, pitchDeg = -10.0),
                current = nonFiniteCurrent,
                alpha = 0.5,
            )
        assertEquals(5.0, sanitized.rollDeg, 1e-6)
        assertEquals(-5.0, sanitized.pitchDeg, 1e-6)
        assertEquals(0.0, SlopeMathEngine.sanitizeAngle(Double.NEGATIVE_INFINITY), 1e-6)
        assertEquals(180.0, SlopeMathEngine.sanitizeAngle(240.0), 1e-6)
    }

    @Test
    fun computeTwoPointCalibrationCancelsSurfaceTiltAndIsolatesSensorBias() {
        val orientationA = TiltSample(rollDeg = 5.5, pitchDeg = 1.2)
        val orientationB = TiltSample(rollDeg = -2.5, pitchDeg = -2.8)

        val offset = SlopeMathEngine.computeTwoPointCalibration(orientationA, orientationB)

        assertEquals(1.5, offset.rollOffsetDeg, 1e-6)
        assertEquals(-0.8, offset.pitchOffsetDeg, 1e-6)
        assertTrue(offset.isTwoPointCalibrated)

        val calibratedReading =
            SlopeMathEngine.buildReading(
                sample = orientationA,
                mode = LevelMode.HORIZONTAL,
                unit = SlopeUnit.DEGREES,
                calibration = offset,
                tare = RelativeTare(),
            )
        assertEquals(4.0, calibratedReading.calibratedRollDeg, 1e-6)
        assertEquals(2.0, calibratedReading.calibratedPitchDeg, 1e-6)
    }

    @Test
    fun convertDegreesToUnitAndFormatReadingCoversAllUnitsAndClamping() {
        assertEquals(12.34, SlopeMathEngine.convertDegreesToUnit(12.34, SlopeUnit.DEGREES), 1e-6)
        assertEquals("12.3°", SlopeMathEngine.formatReading(12.34, SlopeUnit.DEGREES))
        assertEquals("0.0°", SlopeMathEngine.formatReading(-0.02, SlopeUnit.DEGREES))

        assertEquals(100.0, SlopeMathEngine.convertDegreesToUnit(45.0, SlopeUnit.PERCENT_GRADE), 1e-4)
        assertEquals("100.0%", SlopeMathEngine.formatReading(45.0, SlopeUnit.PERCENT_GRADE))

        assertEquals(4.0, SlopeMathEngine.convertDegreesToUnit(18.435, SlopeUnit.ROOF_PITCH), 1e-2)
        assertEquals("4.0:12", SlopeMathEngine.formatReading(18.435, SlopeUnit.ROOF_PITCH))
        assertEquals("4.0:12", SlopeMathEngine.formatReading(-18.435, SlopeUnit.ROOF_PITCH))

        assertEquals(1000.0, SlopeMathEngine.convertDegreesToUnit(45.0, SlopeUnit.MM_PER_METER), 1e-3)
        assertEquals("1000 mm/m", SlopeMathEngine.formatReading(45.0, SlopeUnit.MM_PER_METER))

        val maxPositivePercent = SlopeMathEngine.convertDegreesToUnit(90.0, SlopeUnit.PERCENT_GRADE)
        val clampedPositivePercent = SlopeMathEngine.convertDegreesToUnit(89.5, SlopeUnit.PERCENT_GRADE)
        val maxNegativeMm = SlopeMathEngine.convertDegreesToUnit(-90.0, SlopeUnit.MM_PER_METER)
        val clampedNegativeMm = SlopeMathEngine.convertDegreesToUnit(-89.5, SlopeUnit.MM_PER_METER)

        assertTrue(maxPositivePercent.isFinite())
        assertEquals(clampedPositivePercent, maxPositivePercent, 1e-6)
        assertTrue(maxNegativeMm.isFinite())
        assertEquals(clampedNegativeMm, maxNegativeMm, 1e-6)
    }

    @Test
    fun detectDetentLocksWithinToleranceAndUnlocksOutside() {
        val zeroLocked = SlopeMathEngine.detectDetent(0.25)
        assertTrue(zeroLocked.isLocked)
        assertEquals(0, zeroLocked.detentAngleDeg)
        assertEquals(0.25, zeroLocked.deltaFromDetentDeg, 1e-6)

        val fortyFiveLocked = SlopeMathEngine.detectDetent(44.75)
        assertTrue(fortyFiveLocked.isLocked)
        assertEquals(45, fortyFiveLocked.detentAngleDeg)

        val ninetyLocked = SlopeMathEngine.detectDetent(89.8)
        assertTrue(ninetyLocked.isLocked)
        assertEquals(90, ninetyLocked.detentAngleDeg)

        val negativeNinetyLocked = SlopeMathEngine.detectDetent(-89.75)
        assertTrue(negativeNinetyLocked.isLocked)
        assertEquals(-90, negativeNinetyLocked.detentAngleDeg)

        listOf(0.35, 44.6, 45.4, 89.6).forEach { angle ->
            val unlocked = SlopeMathEngine.detectDetent(angle)
            assertFalse("Expected $angle to be unlocked", unlocked.isLocked)
            assertNull(unlocked.detentAngleDeg)
        }
    }

    @Test
    fun buildReadingAppliesRelativeTareOnlyWhenActive() {
        val sample = TiltSample(rollDeg = 10.0, pitchDeg = 3.0, source = TiltSource.SIMULATED)
        val calibration = CalibrationOffset(rollOffsetDeg = 1.0, pitchOffsetDeg = 0.5, isTwoPointCalibrated = true)
        val inactiveTare = RelativeTare(rollZeroDeg = 9.0, pitchZeroDeg = 2.5, isActive = false)

        val withoutTare =
            SlopeMathEngine.buildReading(
                sample = sample,
                mode = LevelMode.HORIZONTAL,
                unit = SlopeUnit.DEGREES,
                calibration = calibration,
                tare = inactiveTare,
            )
        assertFalse(withoutTare.isTareActive)
        assertEquals(9.0, withoutTare.calibratedRollDeg, 1e-6)
        assertEquals(9.0, withoutTare.effectiveRollDeg, 1e-6)
        assertEquals(9.0, withoutTare.activeAngleDeg, 1e-6)
        assertEquals("9.0°", withoutTare.formattedPrimary)
        assertTrue(withoutTare.isSimulated)

        val activeTare = RelativeTare(rollZeroDeg = 9.0, pitchZeroDeg = 2.5, isActive = true)
        val zeroed =
            SlopeMathEngine.buildReading(
                sample = sample,
                mode = LevelMode.HORIZONTAL,
                unit = SlopeUnit.DEGREES,
                calibration = calibration,
                tare = activeTare,
            )
        assertTrue(zeroed.isTareActive)
        assertEquals(0.0, zeroed.effectiveRollDeg, 1e-6)
        assertEquals(0.0, zeroed.effectivePitchDeg, 1e-6)
        assertEquals(0.0, zeroed.activeAngleDeg, 1e-6)
        assertTrue(zeroed.detent.isLocked)
        assertEquals("0.0°", zeroed.formattedPrimary)

        val shifted =
            SlopeMathEngine.buildReading(
                sample = TiltSample(rollDeg = 13.5, pitchDeg = 3.0, source = TiltSource.SENSOR),
                mode = LevelMode.HORIZONTAL,
                unit = SlopeUnit.DEGREES,
                calibration = calibration,
                tare = activeTare,
            )
        assertEquals(3.5, shifted.effectiveRollDeg, 1e-6)
        assertEquals("3.5°", shifted.formattedPrimary)
        assertFalse(shifted.isSimulated)
    }
}
