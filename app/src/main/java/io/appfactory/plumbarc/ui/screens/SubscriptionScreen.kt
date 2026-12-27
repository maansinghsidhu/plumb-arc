package io.appfactory.plumbarc.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.BuildConfig
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.BillingCatalogState
import io.appfactory.plumbarc.platform.BillingPlanOption
import io.appfactory.plumbarc.platform.BillingProductOffer
import io.appfactory.plumbarc.platform.DistributionInfo
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState
import io.appfactory.plumbarc.ui.components.PlumbArcBrandEmblem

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
    val selectedPlan = uiState.selectedBillingPlan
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
        SubscriptionContent(
            uiState = uiState,
            selectedPlan = selectedPlan,
            onAction = onAction,
            onShowPreviewDialog = { showPreviewActivateDialog = true },
            onOpenLegal = { activeLegalDoc = it },
            modifier = Modifier.padding(innerPadding),
        )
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
private fun SubscriptionContent(
    uiState: PlumbArcUiState,
    selectedPlan: BillingPlanOption,
    onAction: (PlumbArcAction) -> Unit,
    onShowPreviewDialog: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CurrentPlanHeroCard(isPro = uiState.isPro)
        FeatureComparisonCard()
        PricingOptionsCard(
            selectedPlan = selectedPlan,
            isPro = uiState.isPro,
            isBillingLive = uiState.isBillingLive,
            billingCatalog = uiState.billingCatalog,
            onSelectPlan = { onAction(PlumbArcAction.SelectPlan(it)) },
            onContinue = {
                if (uiState.isPro) {
                    onAction(PlumbArcAction.SetPreviewTier(AppTier.FREE))
                } else if (uiState.isBillingLive) {
                    onAction(PlumbArcAction.PurchasePlan(selectedPlan, context.findActivity()))
                } else {
                    onShowPreviewDialog()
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
            onOpenPrivacy = { onOpenLegal(LegalDocumentType.PRIVACY_POLICY) },
            onOpenTerms = { onOpenLegal(LegalDocumentType.TERMS_OF_SERVICE) },
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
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
    if (showPreviewActivateDialog && (BuildConfig.DEBUG || DistributionInfo.IS_FOSS)) {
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

@Suppress("LongParameterList")
@Composable
private fun PricingOptionsCard(
    selectedPlan: BillingPlanOption,
    isPro: Boolean,
    isBillingLive: Boolean,
    billingCatalog: BillingCatalogState,
    onSelectPlan: (BillingPlanOption) -> Unit,
    onContinue: () -> Unit,
) {
    val selectedOffer = billingCatalog.offers[selectedPlan]
    val canSwitchBackToFree = BuildConfig.DEBUG || DistributionInfo.IS_FOSS
    val showCta = (!isPro && (isBillingLive || canSwitchBackToFree)) || (isPro && canSwitchBackToFree)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
        BillingPlanOption.entries.forEach { option ->
            PlanOptionCard(
                option = option,
                offer = billingCatalog.offers[option],
                selected = option == selectedPlan,
                onSelect = { onSelectPlan(option) },
            )
        }

        if (showCta) {
            val selectedPlanTitle = stringResource(selectedPlan.titleRes)
            val ctaText =
                when {
                    isPro -> stringResource(R.string.sub_btn_switch_free)
                    isBillingLive && selectedOffer?.hasIntroOffer == true ->
                        stringResource(R.string.cta_start_intro_7d, selectedOffer.introFormattedPrice.orEmpty())
                    else -> stringResource(R.string.sub_btn_unlock_plan_format, selectedPlanTitle)
                }
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_subscription_upgrade"),
            ) {
                Text(
                    text = ctaText,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        PlanDisclosureNotice(
            isPro = isPro,
            isBillingLive = isBillingLive,
            hasPendingPurchase = billingCatalog.hasPendingPurchase,
            selectedPlan = selectedPlan,
            selectedOffer = selectedOffer,
        )
    }
}

@Composable
private fun PlanDisclosureNotice(
    isPro: Boolean,
    isBillingLive: Boolean,
    hasPendingPurchase: Boolean,
    selectedPlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
) {
    if (hasPendingPurchase) {
        Text(
            text = stringResource(R.string.sub_pending_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_pending_notice"),
        )
    } else if (isBillingLive && !isPro && selectedOffer?.hasIntroOffer == true) {
        Text(
            text =
            stringResource(
                R.string.sub_disclosure_renewal,
                selectedOffer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(selectedPlan, selectedOffer.formattedPrice),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    } else if (isBillingLive && !isPro && selectedPlan.isSubscription) {
        val displayPrice =
            selectedOffer?.formattedPrice?.let { formatOfferCyclePrice(selectedPlan, it) }
                ?: stringResource(selectedPlan.priceRes)
        Text(
            text = stringResource(R.string.sub_disclosure_renewal_standard, displayPrice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    }
}

@Composable
private fun formatOfferCyclePrice(plan: BillingPlanOption, formattedPrice: String): String = when (plan) {
    BillingPlanOption.MONTHLY -> formattedPrice + stringResource(R.string.cycle_short_monthly)
    BillingPlanOption.YEARLY -> formattedPrice + stringResource(R.string.cycle_short_yearly)
    BillingPlanOption.LIFETIME -> formattedPrice
}

@Composable
private fun PlanOptionCard(
    option: BillingPlanOption,
    offer: BillingProductOffer?,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val priceText = offer?.formattedPrice ?: stringResource(option.priceRes)
    val subtitleText =
        if (offer?.hasIntroOffer == true) {
            stringResource(
                R.string.plan_intro_then_cycle,
                offer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(option, offer.formattedPrice),
            )
        } else {
            stringResource(option.subtitleRes)
        }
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
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(option.tag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlanOptionLabelColumn(
                option = option,
                subtitleText = subtitleText,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = priceText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlanOptionLabelColumn(
    option: BillingPlanOption,
    subtitleText: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(option.titleRes),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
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
                        Text(
                            stringResource(R.string.sub_btn_restore),
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onManagePlaySubscription,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_manage_play_subscription"),
                    ) {
                        Text(
                            stringResource(R.string.sub_btn_manage_play),
                            maxLines = 2,
                            textAlign = TextAlign.Center,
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
