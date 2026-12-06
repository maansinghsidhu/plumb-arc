package io.appfactory.plumbarc.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.domain.model.AdvisorResponse
import io.appfactory.plumbarc.domain.model.AdvisorTextKey
import io.appfactory.plumbarc.domain.model.AdvisorTextSpec
import io.appfactory.plumbarc.domain.model.ComplianceNote
import io.appfactory.plumbarc.domain.model.ComplianceNoteKey
import io.appfactory.plumbarc.domain.model.MiterMode
import io.appfactory.plumbarc.domain.model.MiterResult

@Composable
fun MiterResult.localizedSawTableLabel(): String = if (mode == MiterMode.SIMPLE_MITER) {
    stringResource(R.string.miter_saw_label_simple, miterAngleDeg)
} else {
    stringResource(R.string.miter_saw_label_compound, miterAngleDeg, bevelAngleDeg)
}

@Composable
fun MiterResult.localizedSummary(): String = if (mode == MiterMode.SIMPLE_MITER) {
    stringResource(R.string.miter_summary_simple, wallCornerDeg, miterAngleDeg, wallCornerDeg / 2.0)
} else {
    stringResource(R.string.miter_summary_compound, springAngleDeg, wallCornerDeg, miterAngleDeg, bevelAngleDeg)
}

@Composable
fun ComplianceNote.localizedText(): String = when (key) {
    ComplianceNoteKey.STAIR_RISER_EXCEEDS_MAX ->
        stringResource(R.string.note_stair_riser_exceeds, numberArg ?: 0.0)
    ComplianceNoteKey.STAIR_RISER_BELOW_MIN ->
        stringResource(R.string.note_stair_riser_below, numberArg ?: 0.0)
    ComplianceNoteKey.STAIR_RISER_PASS ->
        stringResource(R.string.note_stair_riser_pass, numberArg ?: 0.0)
    ComplianceNoteKey.STAIR_TREAD_BELOW_MIN ->
        stringResource(R.string.note_stair_tread_below, numberArg ?: 0.0)
    ComplianceNoteKey.STAIR_TREAD_PASS ->
        stringResource(R.string.note_stair_tread_pass, numberArg ?: 0.0)
    ComplianceNoteKey.STAIR_COMFORT_IDEAL ->
        stringResource(R.string.note_stair_comfort_ideal, numberArg ?: 0.0)
    ComplianceNoteKey.STAIR_COMFORT_OUTSIDE ->
        stringResource(R.string.note_stair_comfort_outside, numberArg ?: 0.0)
    ComplianceNoteKey.RAMP_SLOPE_PASS ->
        stringResource(R.string.note_ramp_slope_pass, numberArg ?: 12.0)
    ComplianceNoteKey.RAMP_SLOPE_EXCEEDS ->
        stringResource(R.string.note_ramp_slope_exceeds, numberArg ?: 12.0)
    ComplianceNoteKey.RAMP_LANDINGS_REQUIRED ->
        stringResource(R.string.note_ramp_landings_required, intArg ?: 1)
    ComplianceNoteKey.RAMP_LANDINGS_SINGLE_RUN ->
        stringResource(R.string.note_ramp_landings_single)
    ComplianceNoteKey.RAMP_HANDRAILS_REQUIRED ->
        stringResource(R.string.note_ramp_handrails_required)
    ComplianceNoteKey.RAMP_HANDRAILS_OPTIONAL ->
        stringResource(R.string.note_ramp_handrails_optional)
}

@Composable
fun AdvisorTextSpec.localizedText(miterResult: MiterResult? = null): String = when (key) {
    AdvisorTextKey.MITER_EMPTY_HEADLINE -> stringResource(R.string.advisor_miter_empty_headline)
    AdvisorTextKey.MITER_EMPTY_VERDICT -> stringResource(R.string.advisor_miter_empty_verdict)
    AdvisorTextKey.MITER_EMPTY_STEP_1 -> stringResource(R.string.advisor_miter_empty_step1)
    AdvisorTextKey.MITER_CROWN_HEADLINE -> stringResource(R.string.advisor_miter_crown_headline)
    AdvisorTextKey.MITER_SIMPLE_HEADLINE -> stringResource(R.string.advisor_miter_simple_headline)
    AdvisorTextKey.MITER_WARN_NON_SQUARE ->
        stringResource(R.string.advisor_miter_warn_nonsquare, *args.toTypedArray())
    AdvisorTextKey.MITER_WARN_OVER_45 -> stringResource(R.string.advisor_miter_warn_over45)
    AdvisorTextKey.MITER_CROWN_STEP_1 -> stringResource(R.string.advisor_miter_crown_step1)
    AdvisorTextKey.MITER_CROWN_STEP_2 ->
        stringResource(R.string.advisor_miter_crown_step2, *args.toTypedArray())
    AdvisorTextKey.MITER_CROWN_STEP_3 -> stringResource(R.string.advisor_miter_crown_step3)
    AdvisorTextKey.MITER_CROWN_STEP_4 -> stringResource(R.string.advisor_miter_crown_step4)
    AdvisorTextKey.MITER_SIMPLE_STEP_1 ->
        stringResource(R.string.advisor_miter_simple_step1, *args.toTypedArray())
    AdvisorTextKey.MITER_SIMPLE_STEP_2 -> stringResource(R.string.advisor_miter_simple_step2)
    AdvisorTextKey.MITER_SIMPLE_STEP_3 -> stringResource(R.string.advisor_miter_simple_step3)
    AdvisorTextKey.STAIR_EMPTY_HEADLINE -> stringResource(R.string.advisor_stair_empty_headline)
    AdvisorTextKey.STAIR_EMPTY_VERDICT -> stringResource(R.string.advisor_stair_empty_verdict)
    AdvisorTextKey.STAIR_EMPTY_STEP_1 -> stringResource(R.string.advisor_stair_empty_step1)
    AdvisorTextKey.STAIR_HEADLINE -> stringResource(R.string.advisor_stair_headline)
    AdvisorTextKey.STAIR_VERDICT_PASS ->
        stringResource(R.string.advisor_stair_verdict_pass, *args.toTypedArray())
    AdvisorTextKey.STAIR_VERDICT_CHECK -> stringResource(R.string.advisor_stair_verdict_check)
    AdvisorTextKey.STAIR_WARN_VIOLATION -> stringResource(R.string.advisor_stair_warn_violation)
    AdvisorTextKey.STAIR_WARN_STEEP ->
        stringResource(R.string.advisor_stair_warn_steep, *args.toTypedArray())
    AdvisorTextKey.STAIR_STEP_1 ->
        stringResource(R.string.advisor_stair_step1, *args.toTypedArray())
    AdvisorTextKey.STAIR_STEP_2 ->
        stringResource(R.string.advisor_stair_step2, *args.toTypedArray())
    AdvisorTextKey.STAIR_STEP_3 -> stringResource(R.string.advisor_stair_step3)
    AdvisorTextKey.STAIR_STEP_4 -> stringResource(R.string.advisor_stair_step4)
    AdvisorTextKey.RAMP_EMPTY_HEADLINE -> stringResource(R.string.advisor_ramp_empty_headline)
    AdvisorTextKey.RAMP_EMPTY_VERDICT -> stringResource(R.string.advisor_ramp_empty_verdict)
    AdvisorTextKey.RAMP_EMPTY_STEP_1 -> stringResource(R.string.advisor_ramp_empty_step1)
    AdvisorTextKey.RAMP_HEADLINE -> stringResource(R.string.advisor_ramp_headline)
    AdvisorTextKey.RAMP_VERDICT_PASS -> stringResource(R.string.advisor_ramp_verdict_pass)
    AdvisorTextKey.RAMP_VERDICT_FAIL -> stringResource(R.string.advisor_ramp_verdict_fail)
    AdvisorTextKey.RAMP_WARN_STEEP -> stringResource(R.string.advisor_ramp_warn_steep)
    AdvisorTextKey.RAMP_WARN_HANDRAILS -> stringResource(R.string.advisor_ramp_warn_handrails)
    AdvisorTextKey.RAMP_STEP_1 ->
        stringResource(R.string.advisor_ramp_step1, *args.toTypedArray())
    AdvisorTextKey.RAMP_STEP_2 -> stringResource(R.string.advisor_ramp_step2)
    AdvisorTextKey.RAMP_STEP_3_LANDINGS ->
        stringResource(R.string.advisor_ramp_step3_landings, *args.toTypedArray())
    AdvisorTextKey.RAMP_STEP_3_CLEAR -> stringResource(R.string.advisor_ramp_step3_clear)
    AdvisorTextKey.CUSTOM_HEADLINE -> stringResource(R.string.advisor_custom_headline)
    AdvisorTextKey.CUSTOM_VERDICT -> stringResource(R.string.advisor_custom_verdict)
    AdvisorTextKey.CUSTOM_CROWN_STEP_1 -> stringResource(R.string.advisor_custom_crown_1)
    AdvisorTextKey.CUSTOM_CROWN_STEP_2 -> stringResource(R.string.advisor_custom_crown_2)
    AdvisorTextKey.CUSTOM_CROWN_STEP_3 -> stringResource(R.string.advisor_custom_crown_3)
    AdvisorTextKey.CUSTOM_STAIR_STEP_1 -> stringResource(R.string.advisor_custom_stair_1)
    AdvisorTextKey.CUSTOM_STAIR_STEP_2 -> stringResource(R.string.advisor_custom_stair_2)
    AdvisorTextKey.CUSTOM_STAIR_STEP_3 -> stringResource(R.string.advisor_custom_stair_3)
    AdvisorTextKey.CUSTOM_ROOF_STEP_1 -> stringResource(R.string.advisor_custom_roof_1)
    AdvisorTextKey.CUSTOM_ROOF_STEP_2 -> stringResource(R.string.advisor_custom_roof_2)
    AdvisorTextKey.CUSTOM_ROOF_STEP_3 -> stringResource(R.string.advisor_custom_roof_3)
    AdvisorTextKey.CUSTOM_GEN_STEP_1 -> stringResource(R.string.advisor_custom_gen_1)
    AdvisorTextKey.CUSTOM_GEN_STEP_2 -> stringResource(R.string.advisor_custom_gen_2)
    AdvisorTextKey.CUSTOM_GEN_STEP_3 ->
        stringResource(R.string.advisor_custom_gen_3, miterResult?.localizedSawTableLabel().orEmpty())
    AdvisorTextKey.ENGINE_FOSS_OFFLINE -> stringResource(R.string.advisor_engine_foss)
    AdvisorTextKey.ENGINE_PLAY_LOCAL -> stringResource(R.string.advisor_engine_play_local)
    AdvisorTextKey.ENGINE_PLAY_FALLBACK -> stringResource(R.string.advisor_engine_play_fallback)
}

@Composable
fun AdvisorResponse.localizedHeadline(): String = localizedSpecs?.headline?.localizedText() ?: headline

@Composable
fun AdvisorResponse.localizedVerdict(miterResult: MiterResult): String {
    val specs = localizedSpecs ?: return verdict
    return specs.verdict?.localizedText(miterResult) ?: miterResult.localizedSawTableLabel()
}

@Composable
fun AdvisorResponse.localizedSteps(miterResult: MiterResult): List<String> {
    val specs = localizedSpecs ?: return steps
    return specs.steps.map { it.localizedText(miterResult) }
}

@Composable
fun AdvisorResponse.localizedWarnings(): List<String> {
    val specs = localizedSpecs ?: return warnings
    return specs.warnings.map { it.localizedText() }
}

@Composable
fun AdvisorResponse.localizedEngineLabel(): String = localizedSpecs?.engineLabel?.localizedText() ?: engineLabel
