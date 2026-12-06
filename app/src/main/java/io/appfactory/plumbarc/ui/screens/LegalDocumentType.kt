package io.appfactory.plumbarc.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.platform.DistributionInfo

enum class LegalDocumentType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source & Font Licenses"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                PRIVACY_POLICY -> R.string.legal_privacy_title
                TERMS_OF_SERVICE -> R.string.legal_terms_title
                OPEN_SOURCE_LICENSES -> R.string.legal_licenses_title
            }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(type: LegalDocumentType, onDismiss: () -> Unit, onShowStatus: (String) -> Unit = {}) {
    val context = LocalContext.current
    val paragraphs = legalParagraphs(type)
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(text = stringResource(type.titleRes), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                paragraphs.forEach { (heading, body) ->
                    Text(text = heading, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_legal_close"),
            ) {
                Text(stringResource(R.string.action_close))
            }
        },
        dismissButton =
        if (type == LegalDocumentType.PRIVACY_POLICY) {
            {
                TextButton(
                    onClick = { openExternalUrl(context, STUDIO_HUB_PRIVACY_URL, onShowStatus) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_dialog_privacy_web"),
                ) {
                    Text(stringResource(R.string.settings_btn_privacy_web))
                }
            }
        } else {
            null
        },
    )
}

@Composable
private fun legalParagraphs(type: LegalDocumentType): List<Pair<String, String>> = when (type) {
    LegalDocumentType.PRIVACY_POLICY ->
        listOf(
            stringResource(R.string.legal_privacy_h1) to stringResource(R.string.legal_privacy_b1),
            stringResource(R.string.legal_privacy_h2) to stringResource(R.string.legal_privacy_b2),
            stringResource(R.string.legal_privacy_h3_format, DistributionInfo.CHANNEL) to
                stringResource(
                    if (DistributionInfo.IS_FOSS) {
                        R.string.legal_privacy_b3_foss
                    } else {
                        R.string.legal_privacy_b3_play
                    },
                ),
            stringResource(R.string.legal_privacy_h4) to stringResource(R.string.legal_privacy_b4),
        )

    LegalDocumentType.TERMS_OF_SERVICE ->
        listOf(
            stringResource(R.string.legal_terms_h1) to stringResource(R.string.legal_terms_b1),
            stringResource(R.string.legal_terms_h2) to stringResource(R.string.legal_terms_b2),
            stringResource(R.string.legal_terms_h3) to stringResource(R.string.legal_terms_b3),
        )

    LegalDocumentType.OPEN_SOURCE_LICENSES ->
        listOf(
            stringResource(R.string.legal_licenses_h1) to stringResource(R.string.legal_licenses_b1),
            stringResource(R.string.legal_licenses_h2) to stringResource(R.string.legal_licenses_b2),
            stringResource(R.string.legal_licenses_h3) to stringResource(R.string.legal_licenses_b3),
        )
}
