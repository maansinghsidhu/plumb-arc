package io.appfactory.plumbarc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.platform.DistributionInfo

enum class LegalDocumentType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source & Font Licenses"),
}

@Composable
fun LegalDocumentDialog(type: LegalDocumentType, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = type.title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                legalParagraphs(type).forEach { (heading, body) ->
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
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

private fun legalParagraphs(type: LegalDocumentType): List<Pair<String, String>> = when (type) {
    LegalDocumentType.PRIVACY_POLICY ->
        listOf(
            "Offline-First Instrument" to
                "PlumbArc processes all accelerometer tilt readings, 2-point calibrations, miter/stair " +
                "calculations, and surface logbook records locally on your device.",
            "Zero Ads & Zero Trackers" to
                "PlumbArc contains no third-party advertising SDKs, analytics trackers, or behavioral profiling.",
            "Distribution Channel (${DistributionInfo.CHANNEL})" to
                if (DistributionInfo.IS_FOSS) {
                    "The FOSS build requests zero internet permissions and never transmits data off your device."
                } else {
                    "In the Google Play build, Sign-In and Cloud Backup are 100% optional. If you sign in with " +
                        "Google or Email & Password, your backup is stored strictly inside PlumbArc's isolated " +
                        "Firebase tenant and database under your user ID."
                },
            "Account Deletion" to
                "You can export a local JSON backup or permanently delete your cloud account and synced " +
                "cloud backups at any time from Settings -> Account & Cloud Sync -> Delete Account.",
        )

    LegalDocumentType.TERMS_OF_SERVICE ->
        listOf(
            "Workshop Reference Tool" to
                "PlumbArc provides digital leveling, pitch, miter, stair stringer, and ADA ramp math helpers " +
                "for workshop and field layout reference.",
            "Contractor & Code Verification" to
                "Always verify sensor calibration with a physical reference level and confirm local IRC/ADA " +
                "building code requirements before cutting structural framing or permanent installations.",
            "Subscriptions & Local Preview" to
                "Core Spirit Level, units, 2-point calibration, and tare remain free. Pro tools may be " +
                "unlocked via Google Play when live billing is enabled, or evaluated via Pro Preview.",
        )

    LegalDocumentType.OPEN_SOURCE_LICENSES ->
        listOf(
            "PlumbArc Source License" to
                "Open-source under the Apache License 2.0. Repository: github.com/maansinghsidhu/plumb-arc",
            "Bundled Typography (SIL Open Font License 1.1)" to
                "Chakra Petch, JetBrains Mono, and IBM Plex Sans are bundled locally with zero remote font calls.",
            "Android & Jetpack Libraries" to
                "Built with Jetpack Compose, Material 3, Room, DataStore, Glance, and Navigation under Apache 2.0.",
        )
}
