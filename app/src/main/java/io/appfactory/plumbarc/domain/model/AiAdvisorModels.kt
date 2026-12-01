package io.appfactory.plumbarc.domain.model

enum class AdvisorQueryType(
    val label: String,
) {
    CROWN_MITER_SETUP("Crown & Miter Setup"),
    STAIR_CODE_AUDIT("Stair IRC Audit"),
    ADA_RAMP_AUDIT("ADA Ramp Audit"),
    CUSTOM_QUESTION("Custom Question"),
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
