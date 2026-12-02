package io.appfactory.plumbarc.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.DistributionInfo
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState
import io.appfactory.plumbarc.ui.components.PlumbArcBrandEmblem

private enum class BillingPlanOption(val title: String, val price: String, val badge: String?, val subtitle: String) {
    MONTHLY("Monthly", "$2.99 / mo", null, "Flexible month-to-month access"),
    YEARLY("Yearly", "$14.99 / yr", "SAVE 58%", "Best value for active contractors"),
    LIFETIME("Lifetime", "$29.99 once", "ONE-TIME", "Pay once, keep Pro tools forever"),
}

private data class PlanFeatureRow(val feature: String, val inFree: Boolean, val inPro: Boolean = true)

private val PLUMB_ARC_FEATURES =
    listOf(
        PlanFeatureRow("360° Bullseye, Horizontal & Vertical Level", inFree = true),
        PlanFeatureRow("Degrees, % Grade, Roof Pitch (X:12) & mm/m", inFree = true),
        PlanFeatureRow("2-Point Calibration, Relative Tare & Detents", inFree = true),
        PlanFeatureRow("Compound Miter & Crown-Molding Saw Calc", inFree = false),
        PlanFeatureRow("IRC Stair Stringer & ADA Ramp Code Planner", inFree = false),
        PlanFeatureRow("AI Carpentry Troubleshooter", inFree = false),
        PlanFeatureRow("Jobsite Angle Logbook + PDF / PNG Spec Sheets", inFree = false),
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
                title = { Text("PlumbArc Plans", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("btn_subscription_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    val uri = Uri.parse("https://play.google.com/store/account/subscriptions")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                },
                onOpenPrivacy = { activeLegalDoc = LegalDocumentType.PRIVACY_POLICY },
                onOpenTerms = { activeLegalDoc = LegalDocumentType.TERMS_OF_SERVICE },
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showPreviewActivateDialog) {
        PreBillingActivationDialog(
            planTitle = selectedPlan.title,
            onDismiss = { showPreviewActivateDialog = false },
            onActivatePreview = {
                onAction(PlumbArcAction.SetPreviewTier(AppTier.PRO))
                showPreviewActivateDialog = false
            },
        )
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(type = doc, onDismiss = { activeLegalDoc = null })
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
                        text = if (isPro) "PLUMBARC PRO ACTIVE" else "PLUMBARC FREE",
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
                    if (isPro) {
                        "Full Workshop Suite Unlocked"
                    } else {
                        "Upgrade to PlumbArc Pro"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                    if (isPro) {
                        "Miter & crown saw math, IRC stair/ramp layouts, AI troubleshooter, and PDF/PNG spec sheets."
                    } else {
                        "Unlock compound miter & crown formulas, stair/ADA code layout, and spec-sheet exports."
                    },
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
                    text = "Free vs Pro Capabilities",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text("FREE · PRO", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            HorizontalDivider()
            PLUMB_ARC_FEATURES.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = row.feature,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (row.inFree) Icons.Default.CheckCircle else Icons.Default.Lock,
                        contentDescription = if (row.inFree) "Included in Free" else "Pro only",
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
                        contentDescription = "Included in Pro",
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
        Text("Choose a Plan", style = MaterialTheme.typography.titleMedium)
        BillingPlanOption.entries.forEach { option ->
            val selected = option == selectedPlan
            Card(
                onClick = { onSelectPlan(option) },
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
                            Text(option.title, style = MaterialTheme.typography.titleSmall)
                            option.badge?.let { badge ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.extraSmall,
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = option.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = option.price,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_subscription_upgrade"),
        ) {
            Text(
                text = if (isPro) "Switch Back to Free Plan" else "Unlock Pro (${selectedPlan.title})",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
                        Text("Restore", maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onManagePlaySubscription,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_manage_play_subscription"),
                    ) {
                        Text("Manage on Play", maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("btn_sub_terms")) {
                    Text("Terms of Service")
                }
                TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("btn_sub_privacy")) {
                    Text("Privacy Policy")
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
        title = { Text("Try PlumbArc Pro Free") },
        text = {
            Text(
                text =
                if (DistributionInfo.IS_FOSS) {
                    "Activate Pro Preview right now to test every miter, stair, offline advisor, and " +
                        "spec-sheet export feature at no charge."
                } else {
                    "Play Store checkout for the $planTitle plan will be connected at launch. " +
                        "You can activate Pro Preview right now to test every miter, stair, AI, and spec-sheet " +
                        "export feature at no charge."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onActivatePreview, modifier = Modifier.testTag("btn_confirm_activate_preview")) {
                Text("Activate Pro Preview")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Not Now") }
        },
    )
}
