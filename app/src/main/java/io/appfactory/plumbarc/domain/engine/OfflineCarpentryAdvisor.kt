package io.appfactory.plumbarc.domain.engine

import io.appfactory.plumbarc.domain.model.AdvisorLocalizedSpecs
import io.appfactory.plumbarc.domain.model.AdvisorQueryType
import io.appfactory.plumbarc.domain.model.AdvisorRequest
import io.appfactory.plumbarc.domain.model.AdvisorResponse
import io.appfactory.plumbarc.domain.model.AdvisorTextKey
import io.appfactory.plumbarc.domain.model.AdvisorTextSpec
import io.appfactory.plumbarc.domain.model.MiterMode
import io.appfactory.plumbarc.domain.model.MiterResult
import io.appfactory.plumbarc.domain.model.RampResult
import io.appfactory.plumbarc.domain.model.StairResult
import java.util.Locale

/**
 * 100% offline, deterministic carpentry & building-code heuristic engine.
 * Runs natively in `src/foss/` (zero network, zero GMS) and serves as the automatic
 * local preview fallback in `src/play/` when Firebase AI Logic is unprovisioned or offline.
 */
object OfflineCarpentryAdvisor {
    fun advise(
        request: AdvisorRequest,
        engineLabel: String,
        engineKey: AdvisorTextKey? = null,
    ): AdvisorResponse = when (request.queryType) {
        AdvisorQueryType.CROWN_MITER_SETUP -> adviseMiter(request.miterResult, engineLabel, engineKey)
        AdvisorQueryType.STAIR_CODE_AUDIT -> adviseStair(request.stairResult, engineLabel, engineKey)
        AdvisorQueryType.ADA_RAMP_AUDIT -> adviseRamp(request.rampResult, engineLabel, engineKey)
        AdvisorQueryType.CUSTOM_QUESTION -> adviseCustom(request, engineLabel, engineKey)
    }

    private fun adviseMiter(
        result: MiterResult?,
        engineLabel: String,
        engineKey: AdvisorTextKey?,
    ): AdvisorResponse {
        val engineSpec = engineKey?.let { AdvisorTextSpec(it) }
        if (result == null) {
            return AdvisorResponse(
                headline = "Miter & Crown Setup Guide",
                verdict = "Enter a wall corner and spring angle to generate exact saw table settings.",
                steps = listOf("Measure actual corner with PlumbArc Level or protractor before cutting."),
                warnings = emptyList(),
                engineLabel = engineLabel,
                isLiveGemini = false,
                localizedSpecs =
                AdvisorLocalizedSpecs(
                    headline = AdvisorTextSpec(AdvisorTextKey.MITER_EMPTY_HEADLINE),
                    verdict = AdvisorTextSpec(AdvisorTextKey.MITER_EMPTY_VERDICT),
                    steps = listOf(AdvisorTextSpec(AdvisorTextKey.MITER_EMPTY_STEP_1)),
                    engineLabel = engineSpec,
                ),
            )
        }
        val isCompound = result.mode == MiterMode.COMPOUND_CROWN
        val (warnings, warnSpecs) = buildMiterWarnings(result)
        val (steps, stepSpecs) = buildMiterSteps(result, isCompound)
        val headlineKey =
            if (isCompound) AdvisorTextKey.MITER_CROWN_HEADLINE else AdvisorTextKey.MITER_SIMPLE_HEADLINE
        return AdvisorResponse(
            headline = if (isCompound) "Compound Crown Saw Setup" else "Simple Miter Saw Setup",
            verdict = result.sawTableSettingLabel,
            steps = steps,
            warnings = warnings,
            engineLabel = engineLabel,
            isLiveGemini = false,
            localizedSpecs =
            AdvisorLocalizedSpecs(
                headline = AdvisorTextSpec(headlineKey),
                verdict = null,
                steps = stepSpecs,
                warnings = warnSpecs,
                engineLabel = engineSpec,
            ),
        )
    }

    private fun buildMiterWarnings(result: MiterResult): Pair<List<String>, List<AdvisorTextSpec>> {
        val warnings = mutableListOf<String>()
        val warnSpecs = mutableListOf<AdvisorTextSpec>()
        if (result.wallCornerDeg !in 88.0..92.0) {
            warnings +=
                String.format(
                    Locale.US,
                    "Non-square %.1f° wall detected — test-fit two scrap offcuts before cutting finish stock.",
                    result.wallCornerDeg,
                )
            warnSpecs += AdvisorTextSpec(AdvisorTextKey.MITER_WARN_NON_SQUARE, listOf(result.wallCornerDeg))
        }
        if (result.miterAngleDeg > 45.0) {
            warnings += "Miter angle exceeds 45°: verify your miter saw detent stop range or use an auxiliary fence."
            warnSpecs += AdvisorTextSpec(AdvisorTextKey.MITER_WARN_OVER_45)
        }
        return warnings to warnSpecs
    }

    private fun buildMiterSteps(
        result: MiterResult,
        isCompound: Boolean,
    ): Pair<List<String>, List<AdvisorTextSpec>> = if (isCompound) {
        listOf(
            "Lay crown molding flat on the saw table with the ceiling edge against the fence.",
            String.format(
                Locale.US,
                "Set miter table to %.1f° and tilt blade bevel to %.1f°.",
                result.miterAngleDeg,
                result.bevelAngleDeg,
            ),
            "For inside corners, consider coping the mating piece with a coping saw for tighter joints.",
            "Clamp stock securely — compound bevel cuts pull molding toward the fence if unclamped.",
        ) to
            listOf(
                AdvisorTextSpec(AdvisorTextKey.MITER_CROWN_STEP_1),
                AdvisorTextSpec(
                    AdvisorTextKey.MITER_CROWN_STEP_2,
                    listOf(result.miterAngleDeg, result.bevelAngleDeg),
                ),
                AdvisorTextSpec(AdvisorTextKey.MITER_CROWN_STEP_3),
                AdvisorTextSpec(AdvisorTextKey.MITER_CROWN_STEP_4),
            )
    } else {
        listOf(
            String.format(
                Locale.US,
                "Stand trim vertically against the fence and set miter saw to %.1f° (bevel 0.0°).",
                result.miterAngleDeg,
            ),
            "Cut slightly proud (+1/32\") on the first pass and sneak up to the scribe line.",
            "Dry-fit both halves against the corner to verify zero gap at the outer point.",
        ) to
            listOf(
                AdvisorTextSpec(AdvisorTextKey.MITER_SIMPLE_STEP_1, listOf(result.miterAngleDeg)),
                AdvisorTextSpec(AdvisorTextKey.MITER_SIMPLE_STEP_2),
                AdvisorTextSpec(AdvisorTextKey.MITER_SIMPLE_STEP_3),
            )
    }

    private fun adviseStair(
        stair: StairResult?,
        engineLabel: String,
        engineKey: AdvisorTextKey?,
    ): AdvisorResponse {
        val engineSpec = engineKey?.let { AdvisorTextSpec(it) }
        if (stair == null) {
            return AdvisorResponse(
                headline = "IRC Stair Stringer Audit",
                verdict = "Provide total rise and tread run to check IRC R311.7 compliance.",
                steps = listOf("Measure finished-floor to finished-floor rise before laying out stringers."),
                warnings = emptyList(),
                engineLabel = engineLabel,
                isLiveGemini = false,
                localizedSpecs =
                AdvisorLocalizedSpecs(
                    headline = AdvisorTextSpec(AdvisorTextKey.STAIR_EMPTY_HEADLINE),
                    verdict = AdvisorTextSpec(AdvisorTextKey.STAIR_EMPTY_VERDICT),
                    steps = listOf(AdvisorTextSpec(AdvisorTextKey.STAIR_EMPTY_STEP_1)),
                    engineLabel = engineSpec,
                ),
            )
        }
        val (warnings, warnSpecs) = buildStairWarnings(stair)
        val (steps, stepSpecs) = buildStairSteps(stair)
        val verdict =
            if (stair.isIrcCompliant) {
                val pitchLabel = String.format(Locale.US, "%.1f°", stair.pitchDeg)
                "PASS — IRC R311.7 compliant (${stair.riserCount} risers, $pitchLabel pitch)"
            } else {
                "CHECK REQUIRED — Outside IRC R311.7 tolerances"
            }
        val verdictSpec =
            if (stair.isIrcCompliant) {
                AdvisorTextSpec(AdvisorTextKey.STAIR_VERDICT_PASS, listOf(stair.riserCount, stair.pitchDeg))
            } else {
                AdvisorTextSpec(AdvisorTextKey.STAIR_VERDICT_CHECK)
            }
        return AdvisorResponse(
            headline = "IRC Stair Code & Layout Audit",
            verdict = verdict,
            steps = steps,
            warnings = warnings + stair.complianceNotes.filter { it.contains("exceeds") || it.contains("below") },
            engineLabel = engineLabel,
            isLiveGemini = false,
            localizedSpecs =
            AdvisorLocalizedSpecs(
                headline = AdvisorTextSpec(AdvisorTextKey.STAIR_HEADLINE),
                verdict = verdictSpec,
                steps = stepSpecs,
                warnings = warnSpecs,
                engineLabel = engineSpec,
            ),
        )
    }

    private fun buildStairWarnings(stair: StairResult): Pair<List<String>, List<AdvisorTextSpec>> {
        val warnings = mutableListOf<String>()
        val warnSpecs = mutableListOf<AdvisorTextSpec>()
        if (!stair.isIrcCompliant) {
            warnings += "Layout violates IRC R311.7 limits — adjust riser count or tread depth before cutting."
            warnSpecs += AdvisorTextSpec(AdvisorTextKey.STAIR_WARN_VIOLATION)
        }
        if (stair.pitchDeg > 37.5) {
            warnings +=
                String.format(
                    Locale.US,
                    "Pitch %.1f° is steep — verify 6'8\" minimum headroom.",
                    stair.pitchDeg,
                )
            warnSpecs += AdvisorTextSpec(AdvisorTextKey.STAIR_WARN_STEEP, listOf(stair.pitchDeg))
        }
        return warnings to warnSpecs
    }

    private fun buildStairSteps(stair: StairResult): Pair<List<String>, List<AdvisorTextSpec>> = listOf(
        String.format(
            Locale.US,
            "Use 2×12 lumber (>= %.1f\" long) and mark %d risers at %.2f\" × %.2f\" treads.",
            stair.stringerLengthIn,
            stair.riserCount,
            stair.actualRiserIn,
            stair.treadRunIn,
        ),
        String.format(
            Locale.US,
            "Set framing square or circular saw: plumb cut %.1f°, level seat/heel cut %.1f°.",
            stair.plumbCutDeg,
            stair.heelCutDeg,
        ),
        "Drop the bottom riser by the thickness of one finish tread so the first step matches all others.",
        "Leave at least 3.5\" of uncut throat depth along the bottom edge of each stringer.",
    ) to
        listOf(
            AdvisorTextSpec(
                AdvisorTextKey.STAIR_STEP_1,
                listOf(stair.stringerLengthIn, stair.riserCount, stair.actualRiserIn, stair.treadRunIn),
            ),
            AdvisorTextSpec(AdvisorTextKey.STAIR_STEP_2, listOf(stair.plumbCutDeg, stair.heelCutDeg)),
            AdvisorTextSpec(AdvisorTextKey.STAIR_STEP_3),
            AdvisorTextSpec(AdvisorTextKey.STAIR_STEP_4),
        )

    private fun adviseRamp(
        ramp: RampResult?,
        engineLabel: String,
        engineKey: AdvisorTextKey?,
    ): AdvisorResponse {
        val engineSpec = engineKey?.let { AdvisorTextSpec(it) }
        if (ramp == null) {
            return AdvisorResponse(
                headline = "ADA Ramp Compliance Audit",
                verdict = "Enter total rise and target ratio to verify ADA 405 slope rules.",
                steps = listOf("Target 1:12 (8.33%) or gentler for accessible ramps."),
                warnings = emptyList(),
                engineLabel = engineLabel,
                isLiveGemini = false,
                localizedSpecs =
                AdvisorLocalizedSpecs(
                    headline = AdvisorTextSpec(AdvisorTextKey.RAMP_EMPTY_HEADLINE),
                    verdict = AdvisorTextSpec(AdvisorTextKey.RAMP_EMPTY_VERDICT),
                    steps = listOf(AdvisorTextSpec(AdvisorTextKey.RAMP_EMPTY_STEP_1)),
                    engineLabel = engineSpec,
                ),
            )
        }
        val (warnings, warnSpecs) = buildRampWarnings(ramp)
        val (steps, stepSpecs) = buildRampSteps(ramp)
        val verdictSpec =
            AdvisorTextSpec(
                if (ramp.isAdaCompliant) AdvisorTextKey.RAMP_VERDICT_PASS else AdvisorTextKey.RAMP_VERDICT_FAIL,
            )
        return AdvisorResponse(
            headline = "ADA 405 Ramp Audit",
            verdict = if (ramp.isAdaCompliant) "PASS — ADA 1:12 Compliant" else "NON-COMPLIANT — Too Steep for ADA",
            steps = steps,
            warnings = warnings,
            engineLabel = engineLabel,
            isLiveGemini = false,
            localizedSpecs =
            AdvisorLocalizedSpecs(
                headline = AdvisorTextSpec(AdvisorTextKey.RAMP_HEADLINE),
                verdict = verdictSpec,
                steps = stepSpecs,
                warnings = warnSpecs,
                engineLabel = engineSpec,
            ),
        )
    }

    private fun buildRampWarnings(ramp: RampResult): Pair<List<String>, List<AdvisorTextSpec>> {
        val warnings = mutableListOf<String>()
        val warnSpecs = mutableListOf<AdvisorTextSpec>()
        if (!ramp.isAdaCompliant) {
            warnings += "Slope steeper than 1:12 (8.33%) — increase horizontal run to meet ADA 405.2."
            warnSpecs += AdvisorTextSpec(AdvisorTextKey.RAMP_WARN_STEEP)
        }
        if (ramp.handrailsRequired) {
            warnings += "Add continuous handrails 34\"–38\" high on both sides with 12\" top/bottom extensions."
            warnSpecs += AdvisorTextSpec(AdvisorTextKey.RAMP_WARN_HANDRAILS)
        }
        return warnings to warnSpecs
    }

    private fun buildRampSteps(ramp: RampResult): Pair<List<String>, List<AdvisorTextSpec>> = listOf(
        String.format(
            Locale.US,
            "Total horizontal run: %.1f\" (%.1f ft) at 1:%.1f (%.2f° / %.2f%%).",
            ramp.totalRunIn,
            ramp.totalRunIn / 12.0,
            ramp.slopeRatio,
            ramp.slopeDeg,
            ramp.slopePercent,
        ),
        "Maintain minimum 36\" clear width between handrails and cross-slope <= 1:48 (2.08%).",
        if (ramp.landingsRequired > 0) {
            "Include ${ramp.landingsRequired} level 60\"×60\" intermediate resting landing(s)."
        } else {
            "Provide 60\"×60\" clear level landings at top and bottom of the ramp."
        },
    ) to
        listOf(
            AdvisorTextSpec(
                AdvisorTextKey.RAMP_STEP_1,
                listOf(ramp.totalRunIn, ramp.totalRunIn / 12.0, ramp.slopeRatio, ramp.slopeDeg, ramp.slopePercent),
            ),
            AdvisorTextSpec(AdvisorTextKey.RAMP_STEP_2),
            if (ramp.landingsRequired > 0) {
                AdvisorTextSpec(AdvisorTextKey.RAMP_STEP_3_LANDINGS, listOf(ramp.landingsRequired))
            } else {
                AdvisorTextSpec(AdvisorTextKey.RAMP_STEP_3_CLEAR)
            },
        )

    private fun adviseCustom(
        request: AdvisorRequest,
        engineLabel: String,
        engineKey: AdvisorTextKey?,
    ): AdvisorResponse {
        val q = request.userQuestion.lowercase(Locale.US)
        val engineSpec = engineKey?.let { AdvisorTextSpec(it) }
        val (steps, stepSpecs) = customStepsForQuery(q, request.summaryContext)
        return AdvisorResponse(
            headline = "Jobsite Carpentry Troubleshooter",
            verdict = "Offline guidance generated for your active layout parameters.",
            steps = steps,
            warnings = emptyList(),
            engineLabel = engineLabel,
            isLiveGemini = false,
            localizedSpecs =
            AdvisorLocalizedSpecs(
                headline = AdvisorTextSpec(AdvisorTextKey.CUSTOM_HEADLINE),
                verdict = AdvisorTextSpec(AdvisorTextKey.CUSTOM_VERDICT),
                steps = stepSpecs,
                engineLabel = engineSpec,
            ),
        )
    }

    private fun customStepsForQuery(
        q: String,
        summaryContext: String,
    ): Pair<List<String>, List<AdvisorTextSpec>> = when {
        q.contains("crown") || q.contains("miter") || q.contains("bevel") ->
            listOf(
                "Measure the wall corner angle first — old drywall corners are often 88°–92°.",
                "Verify crown spring angle (usually 38° or 45°) before locking bevel and miter stops.",
                "Test on two 12\" scrap blocks and mark left/right wall orientation before finish cuts.",
            ) to
                listOf(
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_CROWN_STEP_1),
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_CROWN_STEP_2),
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_CROWN_STEP_3),
                )
        q.contains("stair") || q.contains("stringer") || q.contains("riser") ->
            listOf(
                "Keep individual risers uniform within 3/8\" across the entire flight (IRC R311.7.5.1).",
                "Target 2R + T between 24\" and 26\" for comfortable stride rhythm.",
                "Remember to subtract finish tread thickness from the bottom riser of the stringer.",
            ) to
                listOf(
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_STAIR_STEP_1),
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_STAIR_STEP_2),
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_STAIR_STEP_3),
                )
        q.contains("roof") || q.contains("pitch") || q.contains("drain") || q.contains("slope") ->
            listOf(
                "Use PlumbArc Roof Pitch (X:12) on a straight rafter or fascia board.",
                "Exterior patios/drains typically need 1–2% grade (10–20 mm/m, ~1/8\" to 1/4\" per foot).",
                "Standard asphalt shingles generally require >= 2:12 pitch (4:12+ preferred).",
            ) to
                listOf(
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_ROOF_STEP_1),
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_ROOF_STEP_2),
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_ROOF_STEP_3),
                )
        else ->
            listOf(
                "Calibrate PlumbArc with 2-point 180° flip calibration before critical layout cuts.",
                "Use Relative Zero (Tare) to transfer an existing rafter or counter angle directly.",
                "Context noted: ${summaryContext.ifBlank { "General jobsite leveling" }}",
            ) to
                listOf(
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_GEN_STEP_1),
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_GEN_STEP_2),
                    AdvisorTextSpec(AdvisorTextKey.CUSTOM_GEN_STEP_3),
                )
    }
}
