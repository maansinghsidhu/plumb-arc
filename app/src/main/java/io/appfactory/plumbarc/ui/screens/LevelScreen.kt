package io.appfactory.plumbarc.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExposureZero
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.domain.model.LevelMode
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState
import io.appfactory.plumbarc.ui.components.LevelVialCanvas
import io.appfactory.plumbarc.ui.theme.NumericReadoutStyle
import java.util.Locale

@Composable
fun LevelScreen(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    onNavigateToLogbook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var wasDetentLocked by rememberSaveable { mutableStateOf(false) }
    val toneGenerator = remember { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60) }.getOrNull() }

    DisposableEffect(Unit) {
        onDispose { toneGenerator?.release() }
    }

    LaunchedEffect(uiState.reading.detent.isLocked, uiState.reading.detent.detentAngleDeg) {
        val nowLocked = uiState.reading.detent.isLocked
        if (nowLocked && !wasDetentLocked) {
            if (uiState.preferences.hapticDetentsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            if (uiState.preferences.audioToneEnabled) {
                runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 80) }
            }
        }
        wasDetentLocked = nowLocked
    }

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LevelHeaderRow(uiState = uiState, onAction = onAction)

        if (!uiState.preferences.onboardingDismissed) {
            OnboardingQuickTipCard(onDismiss = { onAction(PlumbArcAction.DismissOnboarding) })
        }

        ModeSelectorRow(
            selectedMode = uiState.preferences.levelMode,
            onSelect = { onAction(PlumbArcAction.SelectMode(it)) },
        )

        ReadoutAndVialCard(uiState = uiState)

        UnitSwitcherRow(
            selectedUnit = uiState.preferences.selectedUnit,
            onSelect = { onAction(PlumbArcAction.SelectUnit(it)) },
        )

        InstrumentControlsRow(
            uiState = uiState,
            onAction = onAction,
            onQuickLog = {
                if (uiState.isPro) {
                    val modeLabel = context.getString(uiState.preferences.levelMode.shortLabelRes)
                    onAction(
                        PlumbArcAction.SaveCurrentReading(
                            title = context.getString(R.string.level_quick_log_title_format, modeLabel),
                            projectTag = "General",
                            notes = context.getString(R.string.level_quick_log_notes),
                        ),
                    )
                } else {
                    onNavigateToLogbook()
                }
            },
        )

        if (uiState.preferences.simulationModeEnabled) {
            SimulationBenchCard(uiState = uiState, onAction = onAction)
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun LevelHeaderRow(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                stringResource(
                    if (uiState.preferences.calibration.isTwoPointCalibrated) {
                        R.string.level_status_calibrated
                    } else {
                        R.string.level_status_factory_zero
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FilterChip(
            selected = uiState.preferences.simulationModeEnabled,
            onClick = { onAction(PlumbArcAction.SetSimulationMode(!uiState.preferences.simulationModeEnabled)) },
            label = { Text(stringResource(R.string.level_sim_chip), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.testTag("btn_toggle_sim"),
        )
    }
}

@Composable
private fun OnboardingQuickTipCard(onDismiss: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().testTag("onboarding_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.level_tip_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.level_tip_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_onboarding_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.level_tip_dismiss_cd),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModeSelectorRow(selectedMode: LevelMode, onSelect: (LevelMode) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LevelMode.entries.forEach { mode ->
            val tag =
                when (mode) {
                    LevelMode.BULLSEYE -> "mode_bullseye"
                    LevelMode.HORIZONTAL -> "mode_horizontal"
                    LevelMode.VERTICAL -> "mode_vertical"
                }
            FilterChip(
                selected = selectedMode == mode,
                onClick = { onSelect(mode) },
                label = { Text(stringResource(mode.shortLabelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(tag),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadoutAndVialCard(uiState: PlumbArcUiState) {
    val reading = uiState.reading
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrimaryReadoutHeader(uiState = uiState)

            Text(
                text = reading.secondarySummary,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().testTag("secondary_slope_summary"),
            )

            LevelVialCanvas(
                mode = uiState.preferences.levelMode,
                rollDeg = reading.effectiveRollDeg,
                pitchDeg = reading.effectivePitchDeg,
                isDetentLocked = reading.detent.isLocked,
                isHeld = reading.isHeld,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.level_x_roll_format, reading.effectiveRollDeg),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    modifier = Modifier.padding(end = 8.dp).testTag("level_x_roll_text"),
                )
                Text(
                    text = stringResource(R.string.level_y_pitch_format, reading.effectivePitchDeg),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    modifier = Modifier.testTag("level_y_pitch_text"),
                )
            }
        }
    }
}

@Composable
private fun PrimaryReadoutHeader(uiState: PlumbArcUiState) {
    val reading = uiState.reading
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val availableWidthDp = maxWidth.value
        val compactBadgeInline = fontScale < 1.35f && availableWidthDp >= 220f
        val readoutAreaDp = if (compactBadgeInline) (availableWidthDp - 124f).coerceAtLeast(120f) else availableWidthDp
        val charCount = reading.formattedPrimary.length.coerceAtLeast(4)
        val maxVisualDp = readoutAreaDp / (charCount * 0.64f)
        val targetVisualDp = (42f * fontScale).coerceAtMost(maxVisualDp)
        val responsiveFontSize = (targetVisualDp / fontScale).coerceIn(18f, 42f).sp
        val readoutStyle =
            NumericReadoutStyle.copy(
                fontSize = responsiveFontSize,
                lineHeight = (responsiveFontSize.value * 1.1f).sp,
            )
        val readoutColor =
            if (reading.detent.isLocked) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }

        if (compactBadgeInline) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = reading.formattedPrimary,
                    style = readoutStyle,
                    color = readoutColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f).padding(end = 8.dp).testTag("primary_angle_readout"),
                )
                DetentStatusColumn(uiState = uiState)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DetentStatusColumn(
                    uiState = uiState,
                    modifier = Modifier.align(Alignment.End),
                )
                Text(
                    text = reading.formattedPrimary,
                    style = readoutStyle,
                    color = readoutColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth().testTag("primary_angle_readout"),
                )
            }
        }
    }
}

@Composable
private fun DetentStatusColumn(uiState: PlumbArcUiState, modifier: Modifier = Modifier) {
    val reading = uiState.reading
    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        val badgeText =
            when {
                reading.isHeld -> stringResource(R.string.level_badge_hold)
                reading.detent.isLocked ->
                    stringResource(R.string.level_badge_lock_format, reading.detent.detentAngleDeg ?: 0)
                else -> stringResource(reading.unit.shortLabelRes).uppercase(Locale.getDefault())
            }
        Surface(
            color =
            if (reading.detent.isLocked) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            shape = MaterialTheme.shapes.small,
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                color =
                if (reading.detent.isLocked) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp).testTag("detent_badge"),
            )
        }
        if (reading.isTareActive) {
            Text(
                text = stringResource(R.string.level_tare_active),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                modifier = Modifier.padding(top = 4.dp).testTag("tare_active_label"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitSwitcherRow(selectedUnit: SlopeUnit, onSelect: (SlopeUnit) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SlopeUnit.entries.forEach { unit ->
            val tag =
                when (unit) {
                    SlopeUnit.DEGREES -> "unit_degrees"
                    SlopeUnit.PERCENT_GRADE -> "unit_percent"
                    SlopeUnit.ROOF_PITCH -> "unit_pitch"
                    SlopeUnit.MM_PER_METER -> "unit_mm"
                }
            FilterChip(
                selected = selectedUnit == unit,
                onClick = { onSelect(unit) },
                label = { Text(stringResource(unit.shortLabelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(tag),
            )
        }
    }
}

@Composable
private fun InstrumentControlsRow(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    onQuickLog: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HoldAndTareRow(
            isHeld = uiState.reading.isHeld,
            isTareActive = uiState.reading.isTareActive,
            onToggleHold = { onAction(PlumbArcAction.ToggleHold) },
            onToggleTare = { onAction(PlumbArcAction.ToggleTare) },
        )
        CalibrateAndLogRow(
            calibrationStepPending = uiState.calibrationStepPending,
            isPro = uiState.isPro,
            onCalibrate = { onAction(PlumbArcAction.CaptureTwoPointCalibration) },
            onQuickLog = onQuickLog,
        )
    }
}

@Composable
private fun HoldAndTareRow(
    isHeld: Boolean,
    isTareActive: Boolean,
    onToggleHold: () -> Unit,
    onToggleTare: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledTonalButton(
            onClick = onToggleHold,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_hold"),
        ) {
            Icon(
                imageVector = if (isHeld) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(if (isHeld) R.string.level_btn_held else R.string.level_btn_hold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FilledTonalButton(
            onClick = onToggleTare,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_tare"),
        ) {
            Icon(imageVector = Icons.Default.ExposureZero, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text =
                stringResource(
                    if (isTareActive) {
                        R.string.level_btn_clear_tare
                    } else {
                        R.string.level_btn_tare_zero
                    },
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CalibrateAndLogRow(
    calibrationStepPending: Boolean,
    isPro: Boolean,
    onCalibrate: () -> Unit,
    onQuickLog: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onCalibrate,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_calibrate"),
        ) {
            Icon(imageVector = Icons.Default.Tune, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text =
                stringResource(
                    if (calibrationStepPending) {
                        R.string.level_btn_flip_180
                    } else {
                        R.string.level_btn_calibrate
                    },
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onQuickLog,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_quick_log"),
        ) {
            Icon(imageVector = Icons.Default.BookmarkAdd, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text =
                stringResource(
                    if (isPro) R.string.level_btn_log_angle else R.string.level_btn_log_pro,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimulationBenchCard(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
    val roll = uiState.preferences.simulatedRollDeg
    val pitch = uiState.preferences.simulatedPitchDeg
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth().testTag("simulation_bench_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.level_sim_bench_title),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AssistChip(
                    onClick = { onAction(PlumbArcAction.SetSimulatedAngles(0.0, 0.0)) },
                    label = { Text(stringResource(R.string.level_sim_preset_0)) },
                    modifier = Modifier.testTag("sim_preset_0"),
                )
                AssistChip(
                    onClick = { onAction(PlumbArcAction.SetSimulatedAngles(18.4, 0.0)) },
                    label = { Text(stringResource(R.string.level_sim_preset_roof)) },
                    modifier = Modifier.testTag("sim_preset_roof"),
                )
                AssistChip(
                    onClick = { onAction(PlumbArcAction.SetSimulatedAngles(45.0, 0.0)) },
                    label = { Text(stringResource(R.string.level_sim_preset_45)) },
                    modifier = Modifier.testTag("sim_preset_45"),
                )
                AssistChip(
                    onClick = { onAction(PlumbArcAction.SetSimulatedAngles(0.0, 90.0)) },
                    label = { Text(stringResource(R.string.level_sim_preset_90)) },
                    modifier = Modifier.testTag("sim_preset_90"),
                )
            }
            Text(
                text = stringResource(R.string.level_sim_roll_format, roll),
                style = MaterialTheme.typography.labelMedium,
            )
            Slider(
                value = roll.toFloat(),
                onValueChange = { onAction(PlumbArcAction.SetSimulatedAngles(it.toDouble(), pitch)) },
                valueRange = -90f..90f,
                modifier = Modifier.testTag("sim_roll_slider"),
            )
            Text(
                text = stringResource(R.string.level_sim_pitch_format, pitch),
                style = MaterialTheme.typography.labelMedium,
            )
            Slider(
                value = pitch.toFloat(),
                onValueChange = { onAction(PlumbArcAction.SetSimulatedAngles(roll, it.toDouble())) },
                valueRange = -90f..90f,
                modifier = Modifier.testTag("sim_pitch_slider"),
            )
        }
    }
}
