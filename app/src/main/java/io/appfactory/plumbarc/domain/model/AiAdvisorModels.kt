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

data class AdvisorResponse(
    val headline: String,
    val verdict: String,
    val steps: List<String>,
    val warnings: List<String>,
    val engineLabel: String,
    val isLiveGemini: Boolean,
)
