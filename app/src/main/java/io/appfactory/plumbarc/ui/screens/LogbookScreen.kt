package io.appfactory.plumbarc.ui.screens

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.domain.engine.SlopeMathEngine
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState

private val LOG_TAGS = listOf("All", "Roof", "Stairs", "Trim", "Deck", "General")
private val SAVE_TAGS = listOf("Roof", "Stairs", "Trim", "Deck", "General")

@StringRes
private fun logTagLabelRes(tag: String): Int = when (tag) {
    "All" -> R.string.logbook_tag_all
    "Roof" -> R.string.logbook_tag_roof
    "Stairs" -> R.string.logbook_tag_stairs
    "Trim" -> R.string.logbook_tag_trim
    "Deck" -> R.string.logbook_tag_deck
    else -> R.string.logbook_tag_general
}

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
            text = stringResource(R.string.logbook_title),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (!uiState.isPro) {
            ProFeatureGateCard(
                title = stringResource(R.string.logbook_pro_gate_title),
                description = stringResource(R.string.logbook_pro_gate_desc),
                buttonTag = "logbook_unlock_pro_btn",
                onEnablePro = { onAction(PlumbArcAction.SetPreviewTier(AppTier.PRO)) },
                onComparePlans = onOpenPlans,
            )
            Spacer(modifier = Modifier.height(8.dp))
            return@Column
        }

        val defaultTitle = stringResource(R.string.logbook_default_title)
        SaveReadingFormCard(
            liveFormatted = uiState.reading.formattedPrimary,
            titleInput = titleInput,
            notesInput = notesInput,
            chosenTag = chosenTag,
            onTitleChange = { titleInput = it },
            onNotesChange = { notesInput = it },
            onTagChange = { chosenTag = it },
            onSave = {
                onAction(
                    PlumbArcAction.SaveCurrentReading(
                        title = titleInput.ifBlank { defaultTitle },
                        projectTag = chosenTag,
                        notes = notesInput,
                    ),
                )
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
            Text(stringResource(R.string.logbook_empty_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.logbook_empty_body),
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
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.logbook_btn_export_pdf), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onExportPng,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_export_png"),
        ) {
            Icon(Icons.Default.Image, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.logbook_btn_export_png), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                label = { Text(stringResource(logTagLabelRes(tag)), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("logbook_filter_${tag.lowercase()}"),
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
        modifier = Modifier.fillMaxWidth().testTag("logbook_save_form_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.logbook_save_live_format, liveFormatted),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = titleInput,
                onValueChange = onTitleChange,
                label = { Text(stringResource(R.string.logbook_label_input)) },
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
                        label = {
                            Text(stringResource(logTagLabelRes(tag)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        modifier = Modifier.testTag("logbook_save_tag_${tag.lowercase()}"),
                    )
                }
            }
            OutlinedTextField(
                value = notesInput,
                onValueChange = onNotesChange,
                label = { Text(stringResource(R.string.logbook_note_input)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("logbook_notes_input"),
            )
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("logbook_save_btn"),
            ) {
                Text(stringResource(R.string.logbook_btn_save), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LogEntryCard(entry: SurfaceLogEntity, deltaFromLatest: Double, onDelete: () -> Unit) {
    val unit = runCatching { SlopeUnit.valueOf(entry.unitName) }.getOrDefault(SlopeUnit.DEGREES)
    val primary = SlopeMathEngine.formatReading(entry.activeAngleDeg, unit)
    val tagLabel = stringResource(logTagLabelRes(entry.projectTag))
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag("logbook_entry_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${entry.title} · [$tagLabel]",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                    stringResource(
                        R.string.logbook_entry_metrics_format,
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
            IconButton(onClick = onDelete, modifier = Modifier.testTag("logbook_delete_btn")) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.logbook_delete_cd))
            }
        }
    }
}
