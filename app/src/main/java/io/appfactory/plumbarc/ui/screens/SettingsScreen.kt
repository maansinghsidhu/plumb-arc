package io.appfactory.plumbarc.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.BuildConfig
import io.appfactory.plumbarc.data.preferences.ThemeMode
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.platform.AccountState
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.DistributionInfo
import io.appfactory.plumbarc.platform.SyncStatus
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    var showClearCacheConfirm by rememberSaveable { mutableStateOf(false) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }
    var devExpanded by rememberSaveable { mutableStateOf(false) }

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

        AccountSyncSectionCard(
            uiState = uiState,
            onOpenAuth = onNavigateToAuth,
            onSyncNow = { onAction(PlumbArcAction.SyncCloudNow) },
            onRequestLogout = { showLogoutConfirm = true },
            onRequestDeleteAccount = { deleteStep = 1 },
        )

        SubscriptionSummaryCard(
            isPro = uiState.isPro,
            onManagePlan = onNavigateToSubscription,
        )

        CalibrationAndFeedbackCard(uiState = uiState, onAction = onAction)
        AppearanceCard(uiState = uiState, onAction = onAction)
        DataAndPrivacyCard(
            onExportBackup = { onAction(PlumbArcAction.ExportLocalBackup) },
            onClearCache = { showClearCacheConfirm = true },
            onOpenPrivacy = { activeLegalDoc = LegalDocumentType.PRIVACY_POLICY },
            onOpenTerms = { activeLegalDoc = LegalDocumentType.TERMS_OF_SERVICE },
        )
        AboutAndGrowthCard(
            context = context,
            onOpenLicenses = { activeLegalDoc = LegalDocumentType.OPEN_SOURCE_LICENSES },
        )
        DeveloperPreviewCard(
            uiState = uiState,
            expanded = devExpanded,
            onToggleExpanded = { devExpanded = !devExpanded },
            onAction = onAction,
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    SettingsDialogHost(
        uiState = uiState,
        activity = activity,
        showLogoutConfirm = showLogoutConfirm,
        deleteStep = deleteStep,
        showClearCacheConfirm = showClearCacheConfirm,
        activeLegalDoc = activeLegalDoc,
        onDismissLogout = { showLogoutConfirm = false },
        onConfirmLogout = {
            showLogoutConfirm = false
            onAction(PlumbArcAction.SignOut)
        },
        onSetDeleteStep = { deleteStep = it },
        onDismissClearCache = { showClearCacheConfirm = false },
        onConfirmClearCache = {
            showClearCacheConfirm = false
            onAction(PlumbArcAction.ClearExportCache)
        },
        onDismissLegal = { activeLegalDoc = null },
        onAction = onAction,
    )
}

@Composable
private fun SettingsDialogHost(
    uiState: PlumbArcUiState,
    activity: Activity?,
    showLogoutConfirm: Boolean,
    deleteStep: Int,
    showClearCacheConfirm: Boolean,
    activeLegalDoc: LegalDocumentType?,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLegal: () -> Unit,
    onAction: (PlumbArcAction) -> Unit,
) {
    if (showLogoutConfirm) {
        LogoutConfirmationDialog(onDismiss = onDismissLogout, onConfirmLogout = onConfirmLogout)
    }

    val signedInEmail = (uiState.accountState as? AccountState.SignedIn)?.email.orEmpty()
    if (deleteStep == 1) {
        DeleteAccountStepOneDialog(
            email = signedInEmail,
            onDismiss = { onSetDeleteStep(0) },
            onContinueToFinalConfirm = { onSetDeleteStep(2) },
        )
    } else if (deleteStep == 2) {
        DeleteAccountFinalConfirmDialog(
            isLoading = uiState.authLoading,
            onDismiss = { onSetDeleteStep(0) },
            onConfirmDelete = {
                onSetDeleteStep(0)
                onAction(PlumbArcAction.RequestDeleteAccount)
            },
        )
    }

    uiState.deleteAccountReauthRequired?.let { req ->
        DeleteAccountReauthDialog(
            requirement = req,
            activity = activity,
            authError = uiState.authError,
            isLoading = uiState.authLoading,
            onDismiss = { onAction(PlumbArcAction.DismissDeleteAccountReauth) },
            onReauthGoogle = { onAction(PlumbArcAction.ReauthGoogleAndDelete(it)) },
            onReauthPassword = { onAction(PlumbArcAction.ReauthPasswordAndDelete(it)) },
        )
    }

    if (showClearCacheConfirm) {
        ClearCacheConfirmDialog(onDismiss = onDismissClearCache, onConfirmClear = onConfirmClearCache)
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(type = doc, onDismiss = onDismissLegal)
    }
}

@Composable
private fun AccountSyncSectionCard(
    uiState: PlumbArcUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth().testTag("account_sync_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (DistributionInfo.IS_FOSS || !uiState.supportsCloudAccount) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Offline FOSS Storage", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Zero internet permissions · All logs & calibration stay local on device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_auth"),
                ) {
                    Text("Offline Privacy Guarantee", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                when (val account = uiState.accountState) {
                    AccountState.SignedOut -> SignedOutCloudCard(onOpenAuth = onOpenAuth)
                    is AccountState.SignedIn -> SignedInAccountContent(
                        account = account,
                        uiState = uiState,
                        onSyncNow = onSyncNow,
                        onRequestLogout = onRequestLogout,
                        onRequestDeleteAccount = onRequestDeleteAccount,
                    )
                }
            }
        }
    }
}

@Composable
private fun SignedOutCloudCard(onOpenAuth: () -> Unit) {
    Text("Account & Cloud Sync", style = MaterialTheme.typography.titleMedium)
    Text(
        text = "Optional free cloud backup keeps your jobsite surface logbook and 2-point calibration " +
            "safe if you switch phones. Core tools always work offline.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
        onClick = onOpenAuth,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_auth"),
    ) {
        Icon(Icons.Default.Login, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Sign In / Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SignedInAccountContent(
    account: AccountState.SignedIn,
    uiState: PlumbArcUiState,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    val initials =
        account.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "PA" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.email.isNotBlank()) {
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = account.provider,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    SyncStatusRow(syncStatus = uiState.cloudSyncState.status, lastSyncedMs = uiState.cloudSyncState.lastSyncedAtEpochMs)

    val isSyncing = uiState.cloudSyncState.status is SyncStatus.Syncing
    Button(
        onClick = onSyncNow,
        enabled = !isSyncing,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_sync_now"),
    ) {
        if (isSyncing) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
            Icon(Icons.Default.Sync, contentDescription = null)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (isSyncing) "Syncing..." else "Sync Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onRequestLogout,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_account_sign_out"),
        ) {
            Text("Log Out", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onRequestDeleteAccount,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_delete_account"),
        ) {
            Icon(
                Icons.Default.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Delete",
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SyncStatusRow(syncStatus: SyncStatus, lastSyncedMs: Long?) {
    val label =
        when (syncStatus) {
            SyncStatus.Idle -> "Cloud Sync: Ready"
            SyncStatus.Syncing -> "Cloud Sync: Syncing..."
            is SyncStatus.Synced -> {
                val formatted = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(syncStatus.timestampEpochMs))
                "Synced at $formatted · ${syncStatus.summary}"
            }
            is SyncStatus.Error -> syncStatus.message
        }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().testTag("cloud_sync_status_badge"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.CloudDone,
                contentDescription = null,
                tint =
                if (lastSyncedMs != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SubscriptionSummaryCard(isPro: Boolean, onManagePlan: () -> Unit) {
    Card(
        colors =
        CardDefaults.cardColors(
            containerColor =
            if (isPro) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint =
                        if (isPro) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                    Text(
                        text = if (isPro) "PlumbArc Pro" else "PlumbArc Free",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = if (isPro) "PRO" else "FREE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text =
                if (isPro) {
                    "All carpentry, stair/ADA code, AI, and spec-sheet export tools unlocked."
                } else {
                    "Compare Free vs Pro plans for compound miter math, stair layouts & PDF exports."
                },
                style = MaterialTheme.typography.bodySmall,
                color =
                if (isPro) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            OutlinedButton(
                onClick = onManagePlan,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_subscription"),
            ) {
                Text("Subscription & Plan Details", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalibrationAndFeedbackCard(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
    val prefs = uiState.preferences
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Instrument Defaults & Sensor", style = MaterialTheme.typography.titleMedium)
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
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_reset_calibration"),
            ) {
                Text("Reset Calibration to Factory 0.0°", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("Default Slope Unit", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SlopeUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = prefs.selectedUnit == unit,
                        onClick = { onAction(PlumbArcAction.SelectUnit(unit)) },
                        label = { Text(unit.shortLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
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
                subtitle = "Manual roll/pitch sliders for workshop preview & testing",
                checked = prefs.simulationModeEnabled,
                tag = "sim_mode_switch",
                onCheckedChange = { onAction(PlumbArcAction.SetSimulationMode(it)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceCard(uiState: PlumbArcUiState, onAction: (PlumbArcAction) -> Unit) {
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
private fun DataAndPrivacyCard(
    onExportBackup: () -> Unit,
    onClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Data & Privacy", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_export_json_backup"),
                ) {
                    Text("Backup JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_clear_cache"),
                ) {
                    Text("Clear Cache", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("btn_privacy_policy")) {
                    Text("Privacy Policy")
                }
                TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("btn_terms_of_service")) {
                    Text("Terms of Service")
                }
            }
        }
    }
}

@Composable
private fun AboutAndGrowthCard(context: Context, onOpenLicenses: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("About & Feedback", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val url =
                            if (DistributionInfo.IS_FOSS) {
                                "https://github.com/maansinghsidhu/plumb-arc"
                            } else {
                                "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
                            }
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_rate_app"),
                ) {
                    Icon(Icons.Default.StarRate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rate", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        val shareIntent =
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Check out PlumbArc — precision spirit level, roof pitch, and miter saw " +
                                        "calculator: https://github.com/maansinghsidhu/plumb-arc",
                                )
                            }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share PlumbArc")) }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_share_app"),
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(
                onClick = {
                    val url = "https://github.com/maansinghsidhu/plumb-arc/issues/new"
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_send_feedback"),
            ) {
                Icon(Icons.Default.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Send Feedback", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${DistributionInfo.CHANNEL}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenLicenses, modifier = Modifier.testTag("btn_oss_licenses")) {
                    Text("Licenses")
                }
            }
        }
    }
}

@Composable
private fun DeveloperPreviewCard(
    uiState: PlumbArcUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onAction: (PlumbArcAction) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Developer & Preview",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.testTag("dev_preview_section_toggle"),
                ) {
                    Text(if (expanded) "Hide" else "Show")
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                    )
                }
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Preview Pro Tier", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Active tier: ${uiState.tier.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
