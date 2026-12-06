package io.appfactory.plumbarc.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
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
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.BuildConfig
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.data.preferences.ThemeMode
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.platform.AccountState
import io.appfactory.plumbarc.platform.AppLocaleManager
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
    val activity = context.findActivity()
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    var showClearCacheConfirm by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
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
        SettingsCardList(
            context = context,
            uiState = uiState,
            devExpanded = devExpanded,
            onToggleDevExpanded = { devExpanded = !devExpanded },
            onAction = onAction,
            onNavigateToAuth = onNavigateToAuth,
            onNavigateToSubscription = onNavigateToSubscription,
            onRequestLogout = { showLogoutConfirm = true },
            onRequestDeleteAccount = { deleteStep = 1 },
            onOpenLanguagePicker = { showLanguageDialog = true },
            onOpenClearCache = { showClearCacheConfirm = true },
            onOpenLegalDoc = { activeLegalDoc = it },
        )
    }

    SettingsDialogHost(
        uiState = uiState,
        activity = activity,
        showLogoutConfirm = showLogoutConfirm,
        deleteStep = deleteStep,
        showClearCacheConfirm = showClearCacheConfirm,
        showLanguageDialog = showLanguageDialog,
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
        onDismissLanguage = { showLanguageDialog = false },
        onDismissLegal = { activeLegalDoc = null },
        onAction = onAction,
    )
}

@Composable
private fun SettingsCardList(
    context: Context,
    uiState: PlumbArcUiState,
    devExpanded: Boolean,
    onToggleDevExpanded: () -> Unit,
    onAction: (PlumbArcAction) -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToSubscription: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenClearCache: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
) {
    Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.headlineMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    AccountSyncSectionCard(
        context = context,
        uiState = uiState,
        onOpenAuth = onNavigateToAuth,
        onSyncNow = { onAction(PlumbArcAction.SyncCloudNow) },
        onRequestLogout = onRequestLogout,
        onRequestDeleteAccount = onRequestDeleteAccount,
        onShowStatus = { onAction(PlumbArcAction.ShowStatusMessage(it)) },
    )
    SubscriptionSummaryCard(isPro = uiState.isPro, onManagePlan = onNavigateToSubscription)
    CalibrationAndFeedbackCard(uiState = uiState, onAction = onAction)
    AppearanceCard(uiState = uiState, onAction = onAction)
    LanguageSettingsCard(onOpenLanguagePicker = onOpenLanguagePicker)
    DataAndPrivacyCard(
        context = context,
        onExportBackup = { onAction(PlumbArcAction.ExportLocalBackup) },
        onClearCache = onOpenClearCache,
        onOpenPrivacy = { onOpenLegalDoc(LegalDocumentType.PRIVACY_POLICY) },
        onOpenTerms = { onOpenLegalDoc(LegalDocumentType.TERMS_OF_SERVICE) },
        onShowStatus = { onAction(PlumbArcAction.ShowStatusMessage(it)) },
    )
    AboutAndGrowthCard(
        context = context,
        onOpenLicenses = { onOpenLegalDoc(LegalDocumentType.OPEN_SOURCE_LICENSES) },
        onShowStatus = { onAction(PlumbArcAction.ShowStatusMessage(it)) },
    )
    if (BuildConfig.DEBUG) {
        DeveloperPreviewCard(
            uiState = uiState,
            expanded = devExpanded,
            onToggleExpanded = onToggleDevExpanded,
            onAction = onAction,
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun SettingsDialogHost(
    uiState: PlumbArcUiState,
    activity: Activity?,
    showLogoutConfirm: Boolean,
    deleteStep: Int,
    showClearCacheConfirm: Boolean,
    showLanguageDialog: Boolean,
    activeLegalDoc: LegalDocumentType?,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLanguage: () -> Unit,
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
            onShowStatus = { onAction(PlumbArcAction.ShowStatusMessage(it)) },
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
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(
            type = doc,
            onDismiss = onDismissLegal,
            onShowStatus = { onAction(PlumbArcAction.ShowStatusMessage(it)) },
        )
    }
}

@Composable
private fun LanguageSettingsCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            tag = AppLocaleManager.getSelectedLocaleTag(context),
            systemDefaultLabel = stringResource(R.string.language_system_default),
        )
    Card(
        onClick = onOpenLanguagePicker,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("language_settings_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AccountSyncSectionCard(
    context: Context,
    uiState: PlumbArcUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onShowStatus: (String) -> Unit,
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
                        Text(stringResource(R.string.settings_foss_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(R.string.settings_foss_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_auth"),
                ) {
                    Text(stringResource(R.string.settings_foss_btn), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                TextButton(
                    onClick = { openExternalUrl(context, STUDIO_HUB_DELETE_ACCOUNT_URL, onShowStatus) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_delete_account_web"),
                ) {
                    Text(
                        text = stringResource(R.string.settings_btn_delete_account_web),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SignedOutCloudCard(onOpenAuth: () -> Unit) {
    Text(stringResource(R.string.settings_account_title), style = MaterialTheme.typography.titleMedium)
    Text(
        text = stringResource(R.string.settings_account_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
        onClick = onOpenAuth,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_auth"),
    ) {
        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.settings_btn_sign_in_create), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    AccountAvatarHeader(account = account)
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
        Text(
            text = stringResource(if (isSyncing) R.string.settings_syncing else R.string.settings_btn_sync_now),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onRequestLogout,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_account_sign_out"),
        ) {
            Text(stringResource(R.string.settings_btn_log_out), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                text = stringResource(R.string.action_delete),
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AccountAvatarHeader(account: AccountState.SignedIn) {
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
}

@Composable
private fun SyncStatusRow(syncStatus: SyncStatus, lastSyncedMs: Long?) {
    val label =
        when (syncStatus) {
            SyncStatus.Idle -> stringResource(R.string.settings_sync_ready)
            SyncStatus.Syncing -> stringResource(R.string.settings_sync_in_progress)
            is SyncStatus.Synced -> {
                val formatted = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(syncStatus.timestampEpochMs))
                stringResource(R.string.settings_synced_at_format, formatted, syncStatus.summary)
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
    val container =
        if (isPro) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val onContainer =
        if (isPro) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Card(colors = CardDefaults.cardColors(containerColor = container), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SubscriptionSummaryHeader(isPro = isPro)
            Text(
                text =
                stringResource(
                    if (isPro) R.string.settings_sub_pro_desc else R.string.settings_sub_free_desc,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = onContainer,
            )
            OutlinedButton(
                onClick = onManagePlan,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_subscription"),
            ) {
                Text(stringResource(R.string.settings_btn_sub_details), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SubscriptionSummaryHeader(isPro: Boolean) {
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
                if (isPro) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
            )
            Text(
                text =
                stringResource(
                    if (isPro) R.string.settings_sub_pro_title else R.string.settings_sub_free_title,
                ),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
            Text(
                text =
                stringResource(
                    if (isPro) R.string.settings_tier_badge_pro else R.string.settings_tier_badge_free,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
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
            Text(stringResource(R.string.settings_defaults_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                stringResource(
                    R.string.settings_cal_offset_format,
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
                Text(stringResource(R.string.settings_btn_reset_cal), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(stringResource(R.string.settings_default_unit_label), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SlopeUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = prefs.selectedUnit == unit,
                        onClick = { onAction(PlumbArcAction.SelectUnit(unit)) },
                        label = {
                            Text(stringResource(unit.shortLabelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        modifier = Modifier.testTag("settings_unit_${unit.name.lowercase(Locale.US)}"),
                    )
                }
            }
            ToggleRow(
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_subtitle),
                checked = prefs.hapticDetentsEnabled,
                tag = "haptic_switch",
                onCheckedChange = { onAction(PlumbArcAction.SetHapticDetents(it)) },
            )
            ToggleRow(
                title = stringResource(R.string.settings_audio_title),
                subtitle = stringResource(R.string.settings_audio_subtitle),
                checked = prefs.audioToneEnabled,
                tag = "audio_switch",
                onCheckedChange = { onAction(PlumbArcAction.SetAudioTone(it)) },
            )
            ToggleRow(
                title = stringResource(R.string.settings_sim_title),
                subtitle = stringResource(R.string.settings_sim_subtitle),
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
            Text(stringResource(R.string.settings_appearance_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { onAction(PlumbArcAction.SetThemeMode(mode)) },
                        label = {
                            Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        modifier = Modifier.testTag("theme_${mode.name.lowercase(Locale.US)}"),
                    )
                }
            }
            ToggleRow(
                title = stringResource(R.string.settings_dynamic_color_title),
                subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
                checked = prefs.dynamicColorEnabled,
                tag = "dynamic_color_switch",
                onCheckedChange = { onAction(PlumbArcAction.SetDynamicColor(it)) },
            )
        }
    }
}

@Composable
private fun DataAndPrivacyCard(
    context: Context,
    onExportBackup: () -> Unit,
    onClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onShowStatus: (String) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.settings_data_privacy_title), style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_export_json_backup"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_backup_json),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_clear_cache"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_clear_cache),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(
                    onClick = onOpenPrivacy,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_privacy_policy"),
                ) {
                    Text(stringResource(R.string.legal_privacy_title))
                }
                TextButton(
                    onClick = onOpenTerms,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_terms_of_service"),
                ) {
                    Text(stringResource(R.string.legal_terms_title))
                }
            }
            TextButton(
                onClick = { openExternalUrl(context, STUDIO_HUB_PRIVACY_URL, onShowStatus) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_privacy_policy_web"),
            ) {
                Text(
                    text = stringResource(R.string.settings_btn_privacy_web),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AboutAndGrowthCard(context: Context, onOpenLicenses: () -> Unit, onShowStatus: (String) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleMedium)
            AboutRateAndShareRow(context = context, onShowStatus = onShowStatus)
            OutlinedButton(
                onClick = {
                    val url = "https://github.com/maansinghsidhu/plumb-arc/issues/new"
                    openExternalUrl(context, url, onShowStatus)
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_send_feedback"),
            ) {
                Icon(Icons.Default.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.settings_btn_feedback), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                    stringResource(
                        R.string.settings_version_format,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE,
                        DistributionInfo.CHANNEL,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenLicenses, modifier = Modifier.testTag("btn_oss_licenses")) {
                    Text(stringResource(R.string.settings_btn_licenses))
                }
            }
        }
    }
}

@Composable
private fun AboutRateAndShareRow(context: Context, onShowStatus: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {
                val url =
                    if (DistributionInfo.IS_FOSS) {
                        "https://github.com/maansinghsidhu/plumb-arc"
                    } else {
                        "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
                    }
                openExternalUrl(context, url, onShowStatus)
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_rate_app"),
        ) {
            Icon(Icons.Default.StarRate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.settings_btn_rate), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = {
                val shareIntent =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            context.getString(R.string.settings_share_app_text),
                        )
                    }
                runCatching {
                    context.startActivity(
                        Intent.createChooser(
                            shareIntent,
                            context.getString(R.string.settings_share_app_chooser),
                        ),
                    )
                }.onFailure {
                    onShowStatus(context.getString(R.string.error_open_link_failed))
                }
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_share_app"),
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.action_share), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    text = stringResource(R.string.settings_dev_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.testTag("dev_preview_section_toggle"),
                ) {
                    Text(stringResource(if (expanded) R.string.action_hide else R.string.action_show))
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
                        Text(
                            stringResource(R.string.settings_dev_preview_pro),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(R.string.settings_dev_active_tier_format, uiState.tier.name),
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

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
