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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.domain.engine.SlopeMathEngine
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState
import java.util.Locale

private val LOG_TAGS = listOf("All", "Roof", "Stairs", "Trim", "Deck", "General")
private val SAVE_TAGS = listOf("Roof", "Stairs", "Trim", "Deck", "General")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogbookScreen(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    onOpenPlans: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var titleInput by rememberSaveable { mutableStateOf("") }
    var notesInput by rememberSaveable { mutableStateOf("") }
    var chosenTag by rememberSaveable { mutableStateOf("Roof") }

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Jobsite Angle Logbook",
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (!uiState.isPro) {
            ProFeatureGateCard(
                title = "Unlock Room Logbook & Spec Sheet Export",
                description =
                "Preview PlumbArc Pro to log calibrated surface measurements by room/project tag, compare " +
                    "angle deltas, and export printable PDF/PNG jobsite spec sheets.",
                buttonTag = "logbook_unlock_pro_btn",
                onEnablePro = { onAction(PlumbArcAction.SetPreviewTier(AppTier.PRO)) },
                onComparePlans = onOpenPlans,
            )
            Spacer(modifier = Modifier.height(8.dp))
            return@Column
        }

        SaveReadingFormCard(
            liveFormatted = uiState.reading.formattedPrimary,
            titleInput = titleInput,
            notesInput = notesInput,
            chosenTag = chosenTag,
            onTitleChange = { titleInput = it },
            onNotesChange = { notesInput = it },
            onTagChange = { chosenTag = it },
            onSave = {
                onAction(PlumbArcAction.SaveCurrentReading(titleInput, chosenTag, notesInput))
                titleInput = ""
                notesInput = ""
            },
        )

        ExportAndFilterSection(
            selectedTag = uiState.selectedLogTag,
            onExportPdf = { onAction(PlumbArcAction.ExportPdf) },
            onExportPng = { onAction(PlumbArcAction.ExportPng) },
            onSelectTag = { onAction(PlumbArcAction.SelectLogTag(it)) },
        )

        val items = uiState.filteredLogs
        if (items.isEmpty()) {
            LogbookEmptyCard()
        } else {
            val referenceAngle = items.first().activeAngleDeg
            items.forEach { entry ->
                LogEntryCard(
                    entry = entry,
                    deltaFromLatest = entry.activeAngleDeg - referenceAngle,
                    onDelete = { onAction(PlumbArcAction.DeleteLog(entry.id)) },
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun LogbookEmptyCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth().testTag("logbook_empty_state"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("No logged surface angles yet", style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                "Capture your first surface reading above to track roof pitches, stairs, and delta checks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExportAndFilterSection(
    selectedTag: String,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    onSelectTag: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledTonalButton(
            onClick = onExportPdf,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_export_pdf"),
        ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
            Text(" Export PDF", maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onExportPng,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_export_png"),
        ) {
            Icon(Icons.Default.Image, contentDescription = null)
            Text(" Export PNG", maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LOG_TAGS.forEach { tag ->
            FilterChip(
                selected = selectedTag == tag,
                onClick = { onSelectTag(tag) },
                label = { Text(tag, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SaveReadingFormCard(
    liveFormatted: String,
    titleInput: String,
    notesInput: String,
    chosenTag: String,
    onTitleChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onTagChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = "Save Live Reading ($liveFormatted)", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = titleInput,
                onValueChange = onTitleChange,
                label = { Text("Surface label (e.g. North Rafter)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("logbook_title_input"),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SAVE_TAGS.forEach { tag ->
                    FilterChip(
                        selected = chosenTag == tag,
                        onClick = { onTagChange(tag) },
                        label = { Text(tag, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            OutlinedTextField(
                value = notesInput,
                onValueChange = onNotesChange,
                label = { Text("Optional jobsite note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("logbook_save_btn"),
            ) {
                Text("Save Surface Angle", maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LogEntryCard(entry: SurfaceLogEntity, deltaFromLatest: Double, onDelete: () -> Unit) {
    val unit = runCatching { SlopeUnit.valueOf(entry.unitName) }.getOrDefault(SlopeUnit.DEGREES)
    val primary = SlopeMathEngine.formatReading(entry.activeAngleDeg, unit)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${entry.title} · [${entry.projectTag}]",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                    String.format(
                        Locale.US,
                        "%s (Roll %.1f° · Pitch %.1f° · Δ %.1f°)",
                        primary,
                        entry.rollDeg,
                        entry.pitchDeg,
                        deltaFromLatest,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.notes.isNotBlank()) {
                    Text(
                        text = entry.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete measurement")
            }
        }
    }
}
