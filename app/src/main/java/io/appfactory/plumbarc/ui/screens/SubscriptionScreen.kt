package io.appfactory.plumbarc.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.BuildConfig
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.DistributionInfo
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState
import io.appfactory.plumbarc.ui.components.PlumbArcBrandEmblem

private enum class BillingPlanOption(
    @StringRes val titleRes: Int,
    @StringRes val priceRes: Int,
    @StringRes val badgeRes: Int?,
    @StringRes val subtitleRes: Int,
) {
    MONTHLY(
        R.string.plan_monthly_title,
        R.string.plan_monthly_price,
        null,
        R.string.plan_monthly_subtitle,
    ),
    YEARLY(
        R.string.plan_yearly_title,
        R.string.plan_yearly_price,
        R.string.plan_yearly_badge,
        R.string.plan_yearly_subtitle,
    ),
    LIFETIME(
        R.string.plan_lifetime_title,
        R.string.plan_lifetime_price,
        R.string.plan_lifetime_badge,
        R.string.plan_lifetime_subtitle,
    ),
}

private data class PlanFeatureRow(@StringRes val featureRes: Int, val inFree: Boolean)

private val PLUMB_ARC_FEATURES =
    listOf(
        PlanFeatureRow(R.string.plan_feat_levels, inFree = true),
        PlanFeatureRow(R.string.plan_feat_units, inFree = true),
        PlanFeatureRow(R.string.plan_feat_calibration, inFree = true),
        PlanFeatureRow(R.string.plan_feat_miter, inFree = false),
        PlanFeatureRow(R.string.plan_feat_stair_ramp, inFree = false),
        PlanFeatureRow(R.string.plan_feat_ai, inFree = false),
        PlanFeatureRow(R.string.plan_feat_logbook, inFree = false),
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY) }
    var showPreviewActivateDialog by rememberSaveable { mutableStateOf(false) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.sub_screen_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("btn_subscription_back")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CurrentPlanHeroCard(isPro = uiState.isPro)
            FeatureComparisonCard()
            PricingOptionsCard(
                selectedPlan = selectedPlan,
                isPro = uiState.isPro,
                onSelectPlan = { selectedPlan = it },
                onContinue = {
                    if (uiState.isPro) {
                        onAction(PlumbArcAction.SetPreviewTier(AppTier.FREE))
                    } else {
                        showPreviewActivateDialog = true
                    }
                },
            )
            SubscriptionActionsCard(
                onRestorePurchases = { onAction(PlumbArcAction.RefreshEntitlements) },
                onManagePlaySubscription = {
                    openExternalUrl(
                        context = context,
                        url = "https://play.google.com/store/account/subscriptions",
                        onError = { msg -> onAction(PlumbArcAction.ShowStatusMessage(msg)) },
                    )
                },
                onOpenPrivacy = { activeLegalDoc = LegalDocumentType.PRIVACY_POLICY },
                onOpenTerms = { activeLegalDoc = LegalDocumentType.TERMS_OF_SERVICE },
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
    SubscriptionDialogsHost(
        selectedPlan = selectedPlan,
        showPreviewActivateDialog = showPreviewActivateDialog,
        activeLegalDoc = activeLegalDoc,
        onDismissPreview = { showPreviewActivateDialog = false },
        onActivatePreview = {
            onAction(PlumbArcAction.SetPreviewTier(AppTier.PRO))
            showPreviewActivateDialog = false
        },
        onDismissLegal = { activeLegalDoc = null },
        onShowStatus = { onAction(PlumbArcAction.ShowStatusMessage(it)) },
    )
}

@Composable
private fun SubscriptionDialogsHost(
    selectedPlan: BillingPlanOption,
    showPreviewActivateDialog: Boolean,
    activeLegalDoc: LegalDocumentType?,
    onDismissPreview: () -> Unit,
    onActivatePreview: () -> Unit,
    onDismissLegal: () -> Unit,
    onShowStatus: (String) -> Unit,
) {
    if (BuildConfig.DEBUG && showPreviewActivateDialog) {
        PreBillingActivationDialog(
            planTitle = stringResource(selectedPlan.titleRes),
            onDismiss = onDismissPreview,
            onActivatePreview = onActivatePreview,
        )
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(
            type = doc,
            onDismiss = onDismissLegal,
            onShowStatus = onShowStatus,
        )
    }
}

@Composable
private fun CurrentPlanHeroCard(isPro: Boolean) {
    Card(
        colors =
        CardDefaults.cardColors(
            containerColor =
            if (isPro) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        modifier = Modifier.fillMaxWidth().testTag("subscription_status_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PlumbArcBrandEmblem(sizeDp = 64.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text =
                        stringResource(
                            if (isPro) R.string.sub_badge_pro_active else R.string.sub_badge_free,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color =
                        if (isPro) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.sub_hero_pro_title else R.string.sub_hero_free_title,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.sub_hero_pro_desc else R.string.sub_hero_free_desc,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun FeatureComparisonCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                Text(
                    text = stringResource(R.string.sub_comparison_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    stringResource(R.string.sub_comparison_columns),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
            HorizontalDivider()
            PLUMB_ARC_FEATURES.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(row.featureRes),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (row.inFree) Icons.Default.CheckCircle else Icons.Default.Lock,
                        contentDescription =
                        stringResource(
                            if (row.inFree) R.string.sub_cd_included_free else R.string.sub_cd_pro_only,
                        ),
                        tint =
                        if (row.inFree) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = stringResource(R.string.sub_cd_included_pro),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PricingOptionsCard(
    selectedPlan: BillingPlanOption,
    isPro: Boolean,
    onSelectPlan: (BillingPlanOption) -> Unit,
    onContinue: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
        BillingPlanOption.entries.forEach { option ->
            PlanOptionCard(
                option = option,
                selected = option == selectedPlan,
                onSelect = { onSelectPlan(option) },
            )
        }

        if (BuildConfig.DEBUG) {
            val selectedPlanTitle = stringResource(selectedPlan.titleRes)
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_subscription_upgrade"),
            ) {
                Text(
                    text =
                    if (isPro) {
                        stringResource(R.string.sub_btn_switch_free)
                    } else {
                        stringResource(R.string.sub_btn_unlock_plan_format, selectedPlanTitle)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlanOptionCard(option: BillingPlanOption, selected: Boolean, onSelect: () -> Unit) {
    Card(
        onClick = onSelect,
        colors =
        CardDefaults.cardColors(
            containerColor =
            if (selected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border =
        if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = Modifier.fillMaxWidth().testTag("plan_card_${option.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(option.titleRes), style = MaterialTheme.typography.titleSmall)
                    option.badgeRes?.let { badgeRes ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.extraSmall,
                        ) {
                            Text(
                                text = stringResource(badgeRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(option.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(option.priceRes),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SubscriptionActionsCard(
    onRestorePurchases: () -> Unit,
    onManagePlaySubscription: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!DistributionInfo.IS_FOSS) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_restore_purchases"),
                    ) {
                        Text(stringResource(R.string.sub_btn_restore), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onManagePlaySubscription,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_manage_play_subscription"),
                    ) {
                        Text(
                            stringResource(R.string.sub_btn_manage_play),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("btn_sub_terms")) {
                    Text(stringResource(R.string.legal_terms_title))
                }
                TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("btn_sub_privacy")) {
                    Text(stringResource(R.string.legal_privacy_title))
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PreBillingActivationDialog(planTitle: String, onDismiss: () -> Unit, onActivatePreview: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.sub_dialog_preview_title)) },
        text = {
            Text(
                text =
                if (DistributionInfo.IS_FOSS) {
                    stringResource(R.string.sub_dialog_preview_foss)
                } else {
                    stringResource(R.string.sub_dialog_preview_play, planTitle)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onActivatePreview, modifier = Modifier.testTag("btn_confirm_activate_preview")) {
                Text(stringResource(R.string.sub_dialog_preview_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_dismiss_activate_preview")) {
                Text(stringResource(R.string.sub_dialog_preview_dismiss))
            }
        },
    )
}
