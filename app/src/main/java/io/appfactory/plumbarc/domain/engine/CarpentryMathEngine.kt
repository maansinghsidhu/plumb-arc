package io.appfactory.plumbarc.domain.engine

import io.appfactory.plumbarc.domain.model.ComplianceNote
import io.appfactory.plumbarc.domain.model.ComplianceNoteKey
import io.appfactory.plumbarc.domain.model.MiterInput
import io.appfactory.plumbarc.domain.model.MiterMode
import io.appfactory.plumbarc.domain.model.MiterResult
import io.appfactory.plumbarc.domain.model.RampInput
import io.appfactory.plumbarc.domain.model.RampResult
import io.appfactory.plumbarc.domain.model.StairInput
import io.appfactory.plumbarc.domain.model.StairResult
import java.util.Locale
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tan

object CarpentryMathEngine {
    private const val IRC_MAX_RISER_IN = 7.75
    private const val IRC_MIN_RISER_IN = 4.0
    private const val IRC_MIN_TREAD_IN = 10.0
    private const val ADA_MAX_SLOPE_PERCENT = 8.34
    private const val ADA_MAX_RUN_RISE_IN = 30.0
    private const val ADA_HANDRAIL_RISE_IN = 6.0

    private fun Double.finiteOr(fallback: Double): Double = if (isFinite()) this else fallback

    fun calculateMiter(input: MiterInput): MiterResult {
        val corner = input.wallCornerDeg.finiteOr(90.0).coerceIn(20.0, 178.0)
        val spring = input.springAngleDeg.finiteOr(38.0).coerceIn(15.0, 65.0)
        val halfCornerRad = (corner / 2.0) * PI / 180.0
        val springRad = spring * PI / 180.0

        val miterDeg: Double
        val bevelDeg: Double
        val tableLabel: String
        val summary: String

        if (input.mode == MiterMode.SIMPLE_MITER) {
            miterDeg = (90.0 - corner / 2.0).finiteOr(45.0).coerceIn(0.0, 75.0)
            bevelDeg = 0.0
            tableLabel = String.format(Locale.US, "Saw Miter %.1f° · Bevel 0.0°", miterDeg)
            summary =
                String.format(
                    Locale.US,
                    "Simple miter for %.1f° wall corner: set saw table to %.1f° (piece bisector %.1f°).",
                    corner,
                    miterDeg,
                    corner / 2.0,
                )
        } else {
            val miterRad = atan(sin(springRad) / tan(halfCornerRad))
            val bevelArg = (cos(springRad) * cos(halfCornerRad)).finiteOr(0.0).coerceIn(-1.0, 1.0)
            val bevelRad = asin(bevelArg)
            miterDeg = (miterRad * 180.0 / PI).finiteOr(0.0).coerceIn(0.0, 75.0)
            bevelDeg = (bevelRad * 180.0 / PI).finiteOr(0.0).coerceIn(0.0, 60.0)
            tableLabel = String.format(Locale.US, "Flat Cut: Miter %.1f° · Bevel %.1f°", miterDeg, bevelDeg)
            summary =
                String.format(
                    Locale.US,
                    "Crown molding (%.0f° spring) on %.1f° corner laid flat: miter %.1f°, bevel %.1f°.",
                    spring,
                    corner,
                    miterDeg,
                    bevelDeg,
                )
        }

        return MiterResult(
            wallCornerDeg = corner,
            springAngleDeg = spring,
            mode = input.mode,
            miterAngleDeg = miterDeg,
            bevelAngleDeg = bevelDeg,
            complementAngleDeg = (90.0 - miterDeg).finiteOr(45.0).coerceIn(0.0, 90.0),
            sawTableSettingLabel = tableLabel,
            summary = summary,
        )
    }

    fun calculateStairStringer(input: StairInput): StairResult {
        val totalRise = input.totalRiseIn.finiteOr(108.0).coerceIn(12.0, 360.0)
        val maxRiser = input.maxRiserIn.finiteOr(7.75).coerceIn(5.0, 9.0)
        val treadRun = input.desiredTreadRunIn.finiteOr(10.5).coerceIn(7.0, 18.0)

        val riserCount = max(2, ceil(totalRise / maxRiser).toInt())
        val actualRiser = totalRise / riserCount
        val treadCount = riserCount - 1
        val totalRun = treadCount * treadRun
        val stringerLength = hypot(totalRise, totalRun)
        val pitchDeg = atan2(actualRiser, treadRun) * 180.0 / PI
        val heelCutDeg = pitchDeg
        val plumbCutDeg = 90.0 - pitchDeg
        val comfortIndex = (2.0 * actualRiser) + treadRun

        val notes = mutableListOf<String>()
        val noteSpecs = mutableListOf<ComplianceNote>()
        var compliant = true
        if (actualRiser > IRC_MAX_RISER_IN) {
            compliant = false
            notes += String.format(Locale.US, "Riser %.2f\" exceeds IRC 7.75\" max — add 1 riser.", actualRiser)
            noteSpecs += ComplianceNote(ComplianceNoteKey.STAIR_RISER_EXCEEDS_MAX, numberArg = actualRiser)
        } else if (actualRiser < IRC_MIN_RISER_IN) {
            compliant = false
            notes += String.format(Locale.US, "Riser %.2f\" is below 4.00\" minimum.", actualRiser)
            noteSpecs += ComplianceNote(ComplianceNoteKey.STAIR_RISER_BELOW_MIN, numberArg = actualRiser)
        } else {
            notes += String.format(Locale.US, "Riser %.2f\" passes IRC (<= 7.75\").", actualRiser)
            noteSpecs += ComplianceNote(ComplianceNoteKey.STAIR_RISER_PASS, numberArg = actualRiser)
        }

        if (treadRun < IRC_MIN_TREAD_IN) {
            compliant = false
            notes += String.format(Locale.US, "Tread %.2f\" is below IRC 10.00\" minimum.", treadRun)
            noteSpecs += ComplianceNote(ComplianceNoteKey.STAIR_TREAD_BELOW_MIN, numberArg = treadRun)
        } else {
            notes += String.format(Locale.US, "Tread %.2f\" passes IRC (>= 10.00\").", treadRun)
            noteSpecs += ComplianceNote(ComplianceNoteKey.STAIR_TREAD_PASS, numberArg = treadRun)
        }

        val comfortNote =
            if (comfortIndex in 24.0..26.0) {
                noteSpecs += ComplianceNote(ComplianceNoteKey.STAIR_COMFORT_IDEAL, numberArg = comfortIndex)
                String.format(Locale.US, "2R+T = %.2f\" (ideal ergonomic range 24–26\").", comfortIndex)
            } else {
                noteSpecs += ComplianceNote(ComplianceNoteKey.STAIR_COMFORT_OUTSIDE, numberArg = comfortIndex)
                String.format(Locale.US, "2R+T = %.2f\" (outside ideal 24–26\" comfort band).", comfortIndex)
            }
        notes += comfortNote

        return StairResult(
            riserCount = riserCount,
            treadCount = treadCount,
            actualRiserIn = actualRiser,
            treadRunIn = treadRun,
            totalRunIn = totalRun,
            stringerLengthIn = stringerLength,
            pitchDeg = pitchDeg,
            heelCutDeg = heelCutDeg,
            plumbCutDeg = plumbCutDeg,
            comfortIndex = comfortIndex,
            isIrcCompliant = compliant,
            complianceNotes = notes,
            noteSpecs = noteSpecs,
        )
    }

    fun calculateAdaRamp(input: RampInput): RampResult {
        val rise = input.totalRiseIn.finiteOr(24.0).coerceIn(1.0, 240.0)
        val ratio = input.targetRatioRunPerRise.finiteOr(12.0).coerceIn(4.0, 24.0)
        val totalRun = rise * ratio
        val rampLength = hypot(rise, totalRun)
        val slopePercent = (100.0 / ratio)
        val slopeDeg = atan2(1.0, ratio) * 180.0 / PI
        val landingsRequired = floor((rise - 0.01) / ADA_MAX_RUN_RISE_IN).toInt().coerceAtLeast(0)
        val handrailsRequired = rise > ADA_HANDRAIL_RISE_IN
        val isAdaCompliant = slopePercent <= ADA_MAX_SLOPE_PERCENT

        val notes = mutableListOf<String>()
        val noteSpecs = mutableListOf<ComplianceNote>()
        if (isAdaCompliant) {
            notes += String.format(Locale.US, "Slope 1:%.1f (%.2f%%) meets ADA 1:12 max.", ratio, slopePercent)
            noteSpecs += ComplianceNote(ComplianceNoteKey.RAMP_SLOPE_PASS, numberArg = ratio)
        } else {
            notes +=
                String.format(
                    Locale.US,
                    "Slope 1:%.1f (%.2f%%) exceeds ADA 8.33%% (1:12) limit.",
                    ratio,
                    slopePercent,
                )
            noteSpecs += ComplianceNote(ComplianceNoteKey.RAMP_SLOPE_EXCEEDS, numberArg = ratio)
        }
        if (landingsRequired > 0) {
            notes += "Requires $landingsRequired intermediate 60\"×60\" level landing(s) (rise > 30\")."
            noteSpecs += ComplianceNote(ComplianceNoteKey.RAMP_LANDINGS_REQUIRED, intArg = landingsRequired)
        } else {
            notes += "Single run within ADA 30\" max rise between landings."
            noteSpecs += ComplianceNote(ComplianceNoteKey.RAMP_LANDINGS_SINGLE_RUN)
        }
        if (handrailsRequired) {
            notes += "Handrails required on both sides (rise exceeds 6\")."
            noteSpecs += ComplianceNote(ComplianceNoteKey.RAMP_HANDRAILS_REQUIRED)
        } else {
            notes += "Rise <= 6\": handrails optional under ADA 405.8."
            noteSpecs += ComplianceNote(ComplianceNoteKey.RAMP_HANDRAILS_OPTIONAL)
        }

        return RampResult(
            totalRiseIn = rise,
            slopeRatio = ratio,
            slopePercent = slopePercent,
            slopeDeg = slopeDeg,
            totalRunIn = totalRun,
            rampLengthIn = rampLength,
            landingsRequired = landingsRequired,
            handrailsRequired = handrailsRequired,
            isAdaCompliant = isAdaCompliant,
            complianceNotes = notes,
            noteSpecs = noteSpecs,
        )
    }
}
