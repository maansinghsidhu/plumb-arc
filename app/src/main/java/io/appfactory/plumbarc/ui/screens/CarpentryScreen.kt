package io.appfactory.plumbarc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Carpenter
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.BuildConfig
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.domain.model.AdvisorQueryType
import io.appfactory.plumbarc.domain.model.AdvisorResponse
import io.appfactory.plumbarc.domain.model.MiterMode
import io.appfactory.plumbarc.domain.model.MiterResult
import io.appfactory.plumbarc.domain.model.StairRampMode
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState
import io.appfactory.plumbarc.ui.components.MiterCutDiagramCanvas
import io.appfactory.plumbarc.ui.components.StairRampDiagramCanvas
import io.appfactory.plumbarc.ui.localizedEngineLabel
import io.appfactory.plumbarc.ui.localizedHeadline
import io.appfactory.plumbarc.ui.localizedSawTableLabel
import io.appfactory.plumbarc.ui.localizedSteps
import io.appfactory.plumbarc.ui.localizedSummary
import io.appfactory.plumbarc.ui.localizedText
import io.appfactory.plumbarc.ui.localizedVerdict
import io.appfactory.plumbarc.ui.localizedWarnings
import kotlin.math.abs

@Composable
fun CarpentryScreen(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    onOpenPlans: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.carpentry_title),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (!uiState.isPro) {
            ProFeatureGateCard(
                title = stringResource(R.string.carpentry_pro_gate_title),
                description = stringResource(R.string.carpentry_pro_gate_desc),
                buttonTag = "btn_unlock_pro_preview",
                onEnablePro = { onAction(PlumbArcAction.SetPreviewTier(AppTier.PRO)) },
                onComparePlans = onOpenPlans,
            )
            Spacer(modifier = Modifier.height(8.dp))
            return@Column
        }

        MiterCalculatorCard(uiState = uiState, onAction = onAction)
        StairAndRampCard(uiState = uiState, onAction = onAction)
        AiAdvisorCard(uiState = uiState, onAction = onAction)
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun ProFeatureGateCard(
    title: String,
    description: String,
    buttonTag: String,
    onEnablePro: () -> Unit,
    modifier: Modifier = Modifier,
    onComparePlans: (() -> Unit)? = null,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            if (BuildConfig.DEBUG) {
                Button(
                    onClick = onEnablePro,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(buttonTag),
                ) {
                    Text(stringResource(R.string.pro_gate_preview_btn), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onComparePlans != null) {
                OutlinedButton(
                    onClick = onComparePlans,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("${buttonTag}_plans"),
                ) {
                    Text(stringResource(R.string.pro_gate_compare_btn), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MiterCalculatorCard(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
    val input = uiState.miterInput
    val result = uiState.miterResult
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag("miter_result_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Carpenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.carpentry_miter_title),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiterMode.entries.forEach { mode ->
                    val tag = if (mode == MiterMode.SIMPLE_MITER) "miter_mode_simple" else "miter_mode_crown"
                    FilterChip(
                        selected = input.mode == mode,
                        onClick = { onAction(PlumbArcAction.SetMiterMode(mode)) },
                        label = { Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag(tag),
                    )
                }
            }

            MiterCutDiagramCanvas(result = result)

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = result.localizedSawTableLabel(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("miter_setting_readout"),
                    )
                    Text(
                        text = result.localizedSummary(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            MiterAngleControls(uiState = uiState, onAction = onAction)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MiterAngleControls(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
    val input = uiState.miterInput
    Text(
        text = stringResource(R.string.carpentry_wall_corner_format, input.wallCornerDeg),
        style = MaterialTheme.typography.labelLarge,
    )
    Slider(
        value = input.wallCornerDeg.toFloat(),
        onValueChange = { onAction(PlumbArcAction.UpdateWallCorner(it.toDouble())) },
        valueRange = 45f..170f,
        modifier = Modifier.testTag("wall_corner_slider"),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(88.5, 90.0, 120.0, 135.0).forEach { corner ->
            AssistChip(
                onClick = { onAction(PlumbArcAction.UpdateWallCorner(corner)) },
                label = { Text("$corner°") },
                modifier = Modifier.testTag("corner_preset_${corner.toInt()}"),
            )
        }
    }

    if (input.mode == MiterMode.COMPOUND_CROWN) {
        Text(
            text = stringResource(R.string.carpentry_spring_angle_format, input.springAngleDeg),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(38.0, 45.0, 52.0).forEach { spring ->
                FilterChip(
                    selected = abs(input.springAngleDeg - spring) < 0.5,
                    onClick = { onAction(PlumbArcAction.UpdateSpringAngle(spring)) },
                    label = { Text(stringResource(R.string.carpentry_spring_preset_format, spring.toInt())) },
                    modifier = Modifier.testTag("spring_preset_${spring.toInt()}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StairAndRampCard(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag("stair_ramp_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.carpentry_stair_ramp_title),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StairRampMode.entries.forEach { mode ->
                    val tag = if (mode == StairRampMode.STAIR_STRINGER) "planner_mode_stair" else "planner_mode_ramp"
                    FilterChip(
                        selected = uiState.stairRampMode == mode,
                        onClick = { onAction(PlumbArcAction.SetStairRampMode(mode)) },
                        label = { Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag(tag),
                    )
                }
            }

            if (uiState.stairRampMode == StairRampMode.STAIR_STRINGER) {
                StairLayoutSection(uiState = uiState, onAction = onAction)
            } else {
                RampLayoutSection(uiState = uiState, onAction = onAction)
            }
        }
    }
}

@Composable
private fun StairLayoutSection(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
    val stair = uiState.stairResult
    StairRampDiagramCanvas(stairResult = stair, rampResult = null)
    Text(
        text =
        stringResource(
            R.string.carpentry_stair_summary_format,
            stair.riserCount,
            stair.actualRiserIn,
            stair.treadCount,
            stair.treadRunIn,
            stair.stringerLengthIn,
        ),
        style = MaterialTheme.typography.labelLarge,
        color = if (stair.isIrcCompliant) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("stair_summary_text"),
    )
    Text(
        text =
        stringResource(
            R.string.carpentry_stair_angles_format,
            stair.pitchDeg,
            stair.plumbCutDeg,
            stair.heelCutDeg,
        ),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(R.string.carpentry_total_rise_format, uiState.stairInput.totalRiseIn),
        style = MaterialTheme.typography.labelMedium,
    )
    Slider(
        value = uiState.stairInput.totalRiseIn.toFloat(),
        onValueChange = { onAction(PlumbArcAction.UpdateStairRise(it.toDouble())) },
        valueRange = 24f..168f,
        modifier = Modifier.testTag("stair_rise_slider"),
    )
    Text(
        text = stringResource(R.string.carpentry_tread_run_format, uiState.stairInput.desiredTreadRunIn),
        style = MaterialTheme.typography.labelMedium,
    )
    Slider(
        value = uiState.stairInput.desiredTreadRunIn.toFloat(),
        onValueChange = { onAction(PlumbArcAction.UpdateStairTread(it.toDouble())) },
        valueRange = 8.5f..14f,
        modifier = Modifier.testTag("stair_tread_slider"),
    )
    if (stair.noteSpecs.isNotEmpty()) {
        stair.noteSpecs.forEach { spec ->
            Text(text = "• ${spec.localizedText()}", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        stair.complianceNotes.forEach { note ->
            Text(text = "• $note", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun RampLayoutSection(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
    val ramp = uiState.rampResult
    StairRampDiagramCanvas(stairResult = null, rampResult = ramp)
    Text(
        text =
        stringResource(
            R.string.carpentry_ramp_summary_format,
            ramp.slopeRatio,
            ramp.slopePercent,
            ramp.slopeDeg,
            ramp.totalRunIn,
            ramp.landingsRequired,
        ),
        style = MaterialTheme.typography.labelLarge,
        color = if (ramp.isAdaCompliant) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("ramp_summary_text"),
    )
    Text(
        text = stringResource(R.string.carpentry_total_rise_format, uiState.rampInput.totalRiseIn),
        style = MaterialTheme.typography.labelMedium,
    )
    Slider(
        value = uiState.rampInput.totalRiseIn.toFloat(),
        onValueChange = { onAction(PlumbArcAction.UpdateRampRise(it.toDouble())) },
        valueRange = 4f..96f,
        modifier = Modifier.testTag("ramp_rise_slider"),
    )
    Text(
        text = stringResource(R.string.carpentry_ramp_ratio_format, uiState.rampInput.targetRatioRunPerRise),
        style = MaterialTheme.typography.labelMedium,
    )
    Slider(
        value = uiState.rampInput.targetRatioRunPerRise.toFloat(),
        onValueChange = { onAction(PlumbArcAction.UpdateRampRatio(it.toDouble())) },
        valueRange = 6f..16f,
        modifier = Modifier.testTag("ramp_ratio_slider"),
    )
    if (ramp.noteSpecs.isNotEmpty()) {
        ramp.noteSpecs.forEach { spec ->
            Text(text = "• ${spec.localizedText()}", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        ramp.complianceNotes.forEach { note ->
            Text(text = "• $note", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAdvisorCard(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = stringResource(R.string.carpentry_ai_title),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AssistChip(
                    onClick = { onAction(PlumbArcAction.RunAiAdvisor(AdvisorQueryType.CROWN_MITER_SETUP)) },
                    label = { Text(stringResource(R.string.carpentry_ai_chip_crown)) },
                    modifier = Modifier.testTag("ai_audit_crown_btn"),
                )
                AssistChip(
                    onClick = { onAction(PlumbArcAction.RunAiAdvisor(AdvisorQueryType.STAIR_CODE_AUDIT)) },
                    label = { Text(stringResource(R.string.carpentry_ai_chip_stair)) },
                    modifier = Modifier.testTag("ai_audit_stair_btn"),
                )
                AssistChip(
                    onClick = { onAction(PlumbArcAction.RunAiAdvisor(AdvisorQueryType.ADA_RAMP_AUDIT)) },
                    label = { Text(stringResource(R.string.carpentry_ai_chip_ramp)) },
                    modifier = Modifier.testTag("ai_audit_ramp_btn"),
                )
            }
            OutlinedTextField(
                value = uiState.advisorQuestion,
                onValueChange = { onAction(PlumbArcAction.UpdateAdvisorQuestion(it)) },
                label = { Text(stringResource(R.string.carpentry_ai_input_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("ai_question_input"),
            )
            Button(
                onClick = { onAction(PlumbArcAction.RunAiAdvisor(AdvisorQueryType.CUSTOM_QUESTION)) },
                enabled = !uiState.advisorLoading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_ask_btn"),
            ) {
                Text(stringResource(R.string.carpentry_ai_run_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (uiState.advisorLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }

            uiState.advisorResponse?.let { response ->
                AiAdvisorResponseCard(response = response, miterResult = uiState.miterResult)
            }
        }
    }
}

@Composable
private fun AiAdvisorResponseCard(response: AdvisorResponse, miterResult: MiterResult) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("ai_response_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = response.localizedHeadline(), style = MaterialTheme.typography.titleMedium)
            Text(
                text = response.localizedVerdict(miterResult),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            response.localizedSteps(miterResult).forEachIndexed { index, step ->
                Text(text = "${index + 1}. $step", style = MaterialTheme.typography.bodySmall)
            }
            response.localizedWarnings().forEach { warn ->
                Text(
                    text = stringResource(R.string.carpentry_ai_warning_format, warn),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = stringResource(R.string.carpentry_ai_engine_format, response.localizedEngineLabel()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
