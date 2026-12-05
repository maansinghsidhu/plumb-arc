package io.appfactory.plumbarc.domain

import io.appfactory.plumbarc.domain.engine.CarpentryMathEngine
import io.appfactory.plumbarc.domain.engine.OfflineCarpentryAdvisor
import io.appfactory.plumbarc.domain.model.AdvisorQueryType
import io.appfactory.plumbarc.domain.model.AdvisorRequest
import io.appfactory.plumbarc.domain.model.MiterInput
import io.appfactory.plumbarc.domain.model.MiterMode
import io.appfactory.plumbarc.domain.model.RampInput
import io.appfactory.plumbarc.domain.model.StairInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarpentryMathEngineTest {
    @Test
    fun calculateMiterSimpleMiterReturnsExactHalfComplement() {
        val squareCorner =
            CarpentryMathEngine.calculateMiter(
                MiterInput(wallCornerDeg = 90.0, mode = MiterMode.SIMPLE_MITER),
            )
        assertEquals(45.0, squareCorner.miterAngleDeg, 1e-4)
        assertEquals(0.0, squareCorner.bevelAngleDeg, 1e-4)
        assertEquals(45.0, squareCorner.complementAngleDeg, 1e-4)
        assertEquals("Saw Miter 45.0° · Bevel 0.0°", squareCorner.sawTableSettingLabel)

        val obtuseCorner =
            CarpentryMathEngine.calculateMiter(
                MiterInput(wallCornerDeg = 135.0, mode = MiterMode.SIMPLE_MITER),
            )
        assertEquals(22.5, obtuseCorner.miterAngleDeg, 1e-4)
        assertEquals(0.0, obtuseCorner.bevelAngleDeg, 1e-4)
        assertEquals(67.5, obtuseCorner.complementAngleDeg, 1e-4)
    }

    @Test
    fun calculateMiterCompoundCrownMatchesStandardSpringTables() {
        val crown38 =
            CarpentryMathEngine.calculateMiter(
                MiterInput(wallCornerDeg = 90.0, springAngleDeg = 38.0, mode = MiterMode.COMPOUND_CROWN),
            )
        assertEquals(31.6, crown38.miterAngleDeg, 0.1)
        assertEquals(33.9, crown38.bevelAngleDeg, 0.1)

        val crown45 =
            CarpentryMathEngine.calculateMiter(
                MiterInput(wallCornerDeg = 90.0, springAngleDeg = 45.0, mode = MiterMode.COMPOUND_CROWN),
            )
        assertEquals(35.3, crown45.miterAngleDeg, 0.1)
        assertEquals(30.0, crown45.bevelAngleDeg, 0.1)
    }

    @Test
    fun calculateStairStringerChecksIrcComplianceAndGeometry() {
        val compliant =
            CarpentryMathEngine.calculateStairStringer(
                StairInput(totalRiseIn = 108.0, desiredTreadRunIn = 10.5, maxRiserIn = 7.75),
            )
        assertEquals(14, compliant.riserCount)
        assertEquals(13, compliant.treadCount)
        assertEquals(7.71, compliant.actualRiserIn, 0.01)
        assertEquals(136.5, compliant.totalRunIn, 0.01)
        assertTrue(compliant.isIrcCompliant)

        val shallowTread =
            CarpentryMathEngine.calculateStairStringer(
                StairInput(totalRiseIn = 108.0, desiredTreadRunIn = 8.5, maxRiserIn = 7.75),
            )
        assertFalse(shallowTread.isIrcCompliant)
        assertTrue(shallowTread.complianceNotes.any { it.contains("10.00") })
    }

    @Test
    fun calculateAdaRampEvaluatesLandingsHandrailsAndMaxSlope() {
        val singleRun =
            CarpentryMathEngine.calculateAdaRamp(
                RampInput(totalRiseIn = 24.0, targetRatioRunPerRise = 12.0),
            )
        assertEquals(0, singleRun.landingsRequired)
        assertTrue(singleRun.handrailsRequired)
        assertTrue(singleRun.isAdaCompliant)
        assertEquals(288.0, singleRun.totalRunIn, 0.01)

        val multiLanding =
            CarpentryMathEngine.calculateAdaRamp(
                RampInput(totalRiseIn = 36.0, targetRatioRunPerRise = 12.0),
            )
        assertEquals(1, multiLanding.landingsRequired)
        assertTrue(multiLanding.handrailsRequired)
        assertTrue(multiLanding.isAdaCompliant)

        val steepRamp =
            CarpentryMathEngine.calculateAdaRamp(
                RampInput(totalRiseIn = 24.0, targetRatioRunPerRise = 8.0),
            )
        assertEquals(12.5, steepRamp.slopePercent, 0.01)
        assertFalse(steepRamp.isAdaCompliant)
    }

    @Test
    fun offlineCarpentryAdvisorReturnsGuidanceForAllQueryTypes() {
        val miter = CarpentryMathEngine.calculateMiter(MiterInput())
        val stair = CarpentryMathEngine.calculateStairStringer(StairInput())
        val ramp = CarpentryMathEngine.calculateAdaRamp(RampInput())

        AdvisorQueryType.entries.forEach { queryType ->
            val response =
                OfflineCarpentryAdvisor.advise(
                    request =
                    AdvisorRequest(
                        queryType = queryType,
                        summaryContext = "90° corner, 108\" stair rise, 24\" ramp",
                        userQuestion = "How do I check crown miter and roof slope?",
                        miterResult = miter,
                        stairResult = stair,
                        rampResult = ramp,
                    ),
                    engineLabel = "Offline Test Engine",
                )
            assertTrue(response.headline.isNotBlank())
            assertTrue(response.verdict.isNotBlank())
            assertTrue(response.steps.isNotEmpty())
            assertEquals("Offline Test Engine", response.engineLabel)
            assertFalse(response.isLiveGemini)
        }
    }

    @Test
    fun carpentryCalculatorsSanitizeNanAndInfiniteInputs() {
        val nonFiniteValues = listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)

        for (bad in nonFiniteValues) {
            for (mode in MiterMode.entries) {
                val miter =
                    CarpentryMathEngine.calculateMiter(
                        MiterInput(wallCornerDeg = bad, springAngleDeg = bad, mode = mode),
                    )
                assertTrue(miter.wallCornerDeg.isFinite())
                assertTrue(miter.springAngleDeg.isFinite())
                assertTrue(miter.miterAngleDeg.isFinite())
                assertTrue(miter.bevelAngleDeg.isFinite())
                assertTrue(miter.complementAngleDeg.isFinite())
                assertFalse(miter.sawTableSettingLabel.contains("NaN"))
                assertFalse(miter.summary.contains("NaN"))
            }

            val stair =
                CarpentryMathEngine.calculateStairStringer(
                    StairInput(totalRiseIn = bad, desiredTreadRunIn = bad, maxRiserIn = bad),
                )
            assertTrue(stair.actualRiserIn.isFinite())
            assertTrue(stair.treadRunIn.isFinite())
            assertTrue(stair.totalRunIn.isFinite())
            assertTrue(stair.stringerLengthIn.isFinite())
            assertTrue(stair.pitchDeg.isFinite())
            assertTrue(stair.heelCutDeg.isFinite())
            assertTrue(stair.plumbCutDeg.isFinite())
            assertTrue(stair.comfortIndex.isFinite())

            val ramp =
                CarpentryMathEngine.calculateAdaRamp(
                    RampInput(totalRiseIn = bad, targetRatioRunPerRise = bad),
                )
            assertTrue(ramp.totalRiseIn.isFinite())
            assertTrue(ramp.slopeRatio.isFinite())
            assertTrue(ramp.slopePercent.isFinite())
            assertTrue(ramp.slopeDeg.isFinite())
            assertTrue(ramp.totalRunIn.isFinite())
            assertTrue(ramp.rampLengthIn.isFinite())
        }
    }
}
