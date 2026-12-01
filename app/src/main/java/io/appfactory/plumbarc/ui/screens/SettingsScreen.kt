package io.appfactory.plumbarc.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.data.preferences.ThemeMode
import io.appfactory.plumbarc.platform.AccountState
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.DistributionInfo
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Instrument Settings",
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        TierPreviewCard(uiState = uiState, onAction = onAction)
        CalibrationAndFeedbackCard(uiState = uiState, onAction = onAction)
        AppearanceCard(uiState = uiState, onAction = onAction)
        AccountAndPrivacyCard(uiState = uiState, activity = activity, onAction = onAction)
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TierPreviewCard(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Pro Preview Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Active tier: ${uiState.tier.name} (${uiState.entitlementSource.name})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("tier_status_label"),
                )
            }
            Switch(
                checked = uiState.isPro,
                onCheckedChange = { checked ->
                    onAction(PlumbArcAction.SetPreviewTier(if (checked) AppTier.PRO else AppTier.FREE))
                },
                modifier = Modifier.testTag("pro_preview_switch"),
            )
        }
    }
}

@Composable
private fun CalibrationAndFeedbackCard(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
) {
    val prefs = uiState.preferences
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Sensor & Feedback", style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                    String.format(
                        Locale.US,
                        "Calibration Offset — Roll: %.2f° · Pitch: %.2f°",
                        prefs.calibration.rollOffsetDeg,
                        prefs.calibration.pitchOffsetDeg,
                    ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = { onAction(PlumbArcAction.ResetCalibration) },
                modifier = Modifier.fillMaxWidth().testTag("btn_reset_calibration"),
            ) {
                Text("Reset Calibration to Factory 0.0°", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ToggleRow(
                title = "Haptic 0°/45°/90° Detents",
                subtitle = "Vibrate softly when hitting cardinal level angles",
                checked = prefs.hapticDetentsEnabled,
                tag = "haptic_switch",
                onCheckedChange = { onAction(PlumbArcAction.SetHapticDetents(it)) },
            )
            ToggleRow(
                title = "Audio Detent Chirp",
                subtitle = "Hands-free tone confirmation on cardinal lock",
                checked = prefs.audioToneEnabled,
                tag = "audio_switch",
                onCheckedChange = { onAction(PlumbArcAction.SetAudioTone(it)) },
            )
            ToggleRow(
                title = "Simulated Tilt Bench",
                subtitle = "Manual deterministic roll/pitch sliders for bench & emulator testing",
                checked = prefs.simulationModeEnabled,
                tag = "sim_mode_switch",
                onCheckedChange = { onAction(PlumbArcAction.SetSimulationMode(it)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceCard(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
) {
    val prefs = uiState.preferences
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { onAction(PlumbArcAction.SetThemeMode(mode)) },
                        label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("theme_${mode.name.lowercase(Locale.US)}"),
                    )
                }
            }
            ToggleRow(
                title = "Material You Dynamic Color",
                subtitle = "Override anodized billet palette with system wallpaper colors",
                checked = prefs.dynamicColorEnabled,
                tag = "dynamic_color_switch",
                onCheckedChange = { onAction(PlumbArcAction.SetDynamicColor(it)) },
            )
        }
    }
}

@Composable
private fun AccountAndPrivacyCard(
    uiState: PlumbArcUiState,
    activity: Activity?,
    onAction: (PlumbArcAction) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Distribution & Privacy", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Channel: ${DistributionInfo.CHANNEL}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "100% offline core · Zero ads · Zero analytics · Open source under Apache 2.0.",
                style = MaterialTheme.typography.bodySmall,
            )
            when (val account = uiState.accountState) {
                AccountState.SignedOut -> {
                    Button(
                        onClick = { onAction(PlumbArcAction.SignIn(activity)) },
                        modifier = Modifier.fillMaxWidth().testTag("btn_account_sign_in"),
                    ) {
                        Text(
                            text = if (DistributionInfo.IS_FOSS) "Create Local Profile" else "Optional Google Sign-In",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                is AccountState.SignedIn -> {
                    Text(
                        text = "Signed in: ${account.displayName} (${account.provider})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedButton(
                        onClick = { onAction(PlumbArcAction.SignOut) },
                        modifier = Modifier.fillMaxWidth().testTag("btn_account_sign_out"),
                    ) {
                        Text("Sign Out", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}
