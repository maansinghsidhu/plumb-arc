package io.appfactory.plumbarc.domain.model

import androidx.annotation.StringRes
import io.appfactory.plumbarc.R

enum class MiterMode(val label: String) {
    SIMPLE_MITER("Simple Miter"),
    COMPOUND_CROWN("Compound Crown"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SIMPLE_MITER -> R.string.miter_mode_simple
                COMPOUND_CROWN -> R.string.miter_mode_compound
            }
}

data class MiterInput(
    val wallCornerDeg: Double = 90.0,
    val springAngleDeg: Double = 38.0,
    val mode: MiterMode = MiterMode.COMPOUND_CROWN,
)

data class MiterResult(
    val wallCornerDeg: Double,
    val springAngleDeg: Double,
    val mode: MiterMode,
    val miterAngleDeg: Double,
    val bevelAngleDeg: Double,
    val complementAngleDeg: Double,
    val sawTableSettingLabel: String,
    val summary: String,
)

enum class StairRampMode(val label: String) {
    STAIR_STRINGER("Stair Stringer"),
    ADA_RAMP("ADA Ramp"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                STAIR_STRINGER -> R.string.planner_mode_stair
                ADA_RAMP -> R.string.planner_mode_ramp
            }
}

data class StairInput(
    val totalRiseIn: Double = 108.0,
    val desiredTreadRunIn: Double = 10.5,
    val maxRiserIn: Double = 7.75,
)

enum class ComplianceNoteKey {
    STAIR_RISER_EXCEEDS_MAX,
    STAIR_RISER_BELOW_MIN,
    STAIR_RISER_PASS,
    STAIR_TREAD_BELOW_MIN,
    STAIR_TREAD_PASS,
    STAIR_COMFORT_IDEAL,
    STAIR_COMFORT_OUTSIDE,
    RAMP_SLOPE_PASS,
    RAMP_SLOPE_EXCEEDS,
    RAMP_LANDINGS_REQUIRED,
    RAMP_LANDINGS_SINGLE_RUN,
    RAMP_HANDRAILS_REQUIRED,
    RAMP_HANDRAILS_OPTIONAL,
}

data class ComplianceNote(val key: ComplianceNoteKey, val numberArg: Double? = null, val intArg: Int? = null)

data class StairResult(
    val riserCount: Int,
    val treadCount: Int,
    val actualRiserIn: Double,
    val treadRunIn: Double,
    val totalRunIn: Double,
    val stringerLengthIn: Double,
    val pitchDeg: Double,
    val heelCutDeg: Double,
    val plumbCutDeg: Double,
    val comfortIndex: Double,
    val isIrcCompliant: Boolean,
    val complianceNotes: List<String>,
    val noteSpecs: List<ComplianceNote> = emptyList(),
)

data class RampInput(val totalRiseIn: Double = 24.0, val targetRatioRunPerRise: Double = 12.0)

data class RampResult(
    val totalRiseIn: Double,
    val slopeRatio: Double,
    val slopePercent: Double,
    val slopeDeg: Double,
    val totalRunIn: Double,
    val rampLengthIn: Double,
    val landingsRequired: Int,
    val handrailsRequired: Boolean,
    val isAdaCompliant: Boolean,
    val complianceNotes: List<String>,
    val noteSpecs: List<ComplianceNote> = emptyList(),
)
