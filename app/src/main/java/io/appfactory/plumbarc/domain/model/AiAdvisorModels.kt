package io.appfactory.plumbarc.domain.model

import androidx.annotation.StringRes
import io.appfactory.plumbarc.R

enum class AdvisorQueryType(val label: String) {
    CROWN_MITER_SETUP("Crown & Miter Setup"),
    STAIR_CODE_AUDIT("Stair IRC Audit"),
    ADA_RAMP_AUDIT("ADA Ramp Audit"),
    CUSTOM_QUESTION("Custom Question"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                CROWN_MITER_SETUP -> R.string.advisor_query_crown
                STAIR_CODE_AUDIT -> R.string.advisor_query_stair
                ADA_RAMP_AUDIT -> R.string.advisor_query_ramp
                CUSTOM_QUESTION -> R.string.advisor_query_custom
            }
}

data class AdvisorRequest(
    val queryType: AdvisorQueryType,
    val summaryContext: String,
    val userQuestion: String = "",
    val miterResult: MiterResult? = null,
    val stairResult: StairResult? = null,
    val rampResult: RampResult? = null,
)

enum class AdvisorTextKey {
    MITER_EMPTY_HEADLINE,
    MITER_EMPTY_VERDICT,
    MITER_EMPTY_STEP_1,
    MITER_CROWN_HEADLINE,
    MITER_SIMPLE_HEADLINE,
    MITER_WARN_NON_SQUARE,
    MITER_WARN_OVER_45,
    MITER_CROWN_STEP_1,
    MITER_CROWN_STEP_2,
    MITER_CROWN_STEP_3,
    MITER_CROWN_STEP_4,
    MITER_SIMPLE_STEP_1,
    MITER_SIMPLE_STEP_2,
    MITER_SIMPLE_STEP_3,
    STAIR_EMPTY_HEADLINE,
    STAIR_EMPTY_VERDICT,
    STAIR_EMPTY_STEP_1,
    STAIR_HEADLINE,
    STAIR_VERDICT_PASS,
    STAIR_VERDICT_CHECK,
    STAIR_WARN_VIOLATION,
    STAIR_WARN_STEEP,
    STAIR_STEP_1,
    STAIR_STEP_2,
    STAIR_STEP_3,
    STAIR_STEP_4,
    RAMP_EMPTY_HEADLINE,
    RAMP_EMPTY_VERDICT,
    RAMP_EMPTY_STEP_1,
    RAMP_HEADLINE,
    RAMP_VERDICT_PASS,
    RAMP_VERDICT_FAIL,
    RAMP_WARN_STEEP,
    RAMP_WARN_HANDRAILS,
    RAMP_STEP_1,
    RAMP_STEP_2,
    RAMP_STEP_3_LANDINGS,
    RAMP_STEP_3_CLEAR,
    CUSTOM_HEADLINE,
    CUSTOM_VERDICT,
    CUSTOM_CROWN_STEP_1,
    CUSTOM_CROWN_STEP_2,
    CUSTOM_CROWN_STEP_3,
    CUSTOM_STAIR_STEP_1,
    CUSTOM_STAIR_STEP_2,
    CUSTOM_STAIR_STEP_3,
    CUSTOM_ROOF_STEP_1,
    CUSTOM_ROOF_STEP_2,
    CUSTOM_ROOF_STEP_3,
    CUSTOM_GEN_STEP_1,
    CUSTOM_GEN_STEP_2,
    CUSTOM_GEN_STEP_3,
    ENGINE_FOSS_OFFLINE,
    ENGINE_PLAY_LOCAL,
    ENGINE_PLAY_FALLBACK,
}

data class AdvisorTextSpec(val key: AdvisorTextKey, val args: List<Any> = emptyList())

data class AdvisorLocalizedSpecs(
    val headline: AdvisorTextSpec,
    val verdict: AdvisorTextSpec? = null,
    val steps: List<AdvisorTextSpec> = emptyList(),
    val warnings: List<AdvisorTextSpec> = emptyList(),
    val engineLabel: AdvisorTextSpec? = null,
)

data class AdvisorResponse(
    val headline: String,
    val verdict: String,
    val steps: List<String>,
    val warnings: List<String>,
    val engineLabel: String,
    val isLiveGemini: Boolean,
    val localizedSpecs: AdvisorLocalizedSpecs? = null,
)
