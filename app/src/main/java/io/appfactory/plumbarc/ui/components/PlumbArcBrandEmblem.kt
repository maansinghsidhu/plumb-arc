package io.appfactory.plumbarc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.ui.theme.LocalPlumbArcColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Canvas emblem matching PlumbArc's anodized machinist & laser-etched brass level identity.
 */
@Composable
fun PlumbArcBrandEmblem(modifier: Modifier = Modifier, sizeDp: Dp = 88.dp, description: String? = null) {
    val resolvedDescription = description ?: stringResource(R.string.brand_emblem_cd)
    val extras = LocalPlumbArcColors.current
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val primary = MaterialTheme.colorScheme.primary

    Canvas(
        modifier =
        modifier
            .size(sizeDp)
            .semantics { contentDescription = resolvedDescription },
    ) {
        val radius = size.minDimension * 0.44f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Outer machined bezel
        drawCircle(color = extras.vialBezel, radius = radius * 1.08f, center = center)
        drawCircle(
            brush =
            Brush.radialGradient(
                colors = listOf(extras.vialFluid, surfaceVariant),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )

        // Etched brass degree ticks around bezel
        for (deg in 0 until 360 step 30) {
            val rad = deg * PI / 180.0
            val inner = if (deg % 90 == 0) radius * 0.72f else radius * 0.84f
            drawLine(
                color = extras.etchedBrass,
                start = Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat()),
                end = Offset(center.x + (cos(rad) * radius).toFloat(), center.y + (sin(rad) * radius).toFloat()),
                strokeWidth = if (deg % 90 == 0) 3.5f else 2f,
                cap = StrokeCap.Round,
            )
        }

        // Cyan laser plumb crosshair
        drawLine(
            color = extras.plumbLaser.copy(alpha = 0.7f),
            start = Offset(center.x - radius * 0.65f, center.y),
            end = Offset(center.x + radius * 0.65f, center.y),
            strokeWidth = 2.5f,
        )
        drawLine(
            color = extras.plumbLaser.copy(alpha = 0.7f),
            start = Offset(center.x, center.y - radius * 0.65f),
            end = Offset(center.x, center.y + radius * 0.65f),
            strokeWidth = 2.5f,
        )

        // Center chartreuse spirit bubble & meniscus ring
        drawCircle(
            color = extras.vialBubble,
            radius = radius * 0.28f,
            center = Offset(center.x + radius * 0.06f, center.y - radius * 0.06f),
        )
        drawCircle(
            color = primary,
            radius = radius * 0.34f,
            center = center,
            style = Stroke(width = 3.5f),
        )
    }
}
