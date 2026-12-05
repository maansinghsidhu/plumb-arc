package io.appfactory.plumbarc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.domain.model.MiterResult
import io.appfactory.plumbarc.domain.model.RampResult
import io.appfactory.plumbarc.domain.model.StairResult
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive blueprint Canvas rendering the miter saw blade kerf & bevel arc.
 */
@Composable
fun MiterCutDiagramCanvas(result: MiterResult, modifier: Modifier = Modifier) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurfaceVariant

    val safeMiterDeg = if (result.miterAngleDeg.isFinite()) result.miterAngleDeg.coerceIn(0.0, 75.0) else 0.0
    val safeBevelDeg = if (result.bevelAngleDeg.isFinite()) result.bevelAngleDeg.coerceIn(0.0, 60.0) else 0.0
    val diagramDescription = stringResource(R.string.carpentry_miter_diagram_cd_format, result.sawTableSettingLabel)

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(172.dp)
            .testTag("miter_diagram_canvas")
            .semantics {
                contentDescription = diagramDescription
            },
    ) {
        drawRect(color = surface)
        val cx = size.width * 0.5f
        val fenceY = size.height * 0.78f
        val radius = size.minDimension * 0.56f

        // Saw fence baseline
        drawLine(
            color = onSurface,
            start = Offset(24f, fenceY),
            end = Offset(size.width - 24f, fenceY),
            strokeWidth = 6f,
        )

        // Protractor semicircle
        drawArc(
            color = tertiaryColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - radius, fenceY - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 3f),
        )

        // 0° perpendicular reference dashed line
        drawLine(
            color = onSurface.copy(alpha = 0.72f),
            start = Offset(cx, fenceY),
            end = Offset(cx, fenceY - radius * 1.05f),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
        )

        // Miter blade kerf line
        val miterRad = (90.0 - safeMiterDeg) * PI / 180.0
        val bladeEnd =
            Offset(
                cx + (cos(miterRad) * radius * 1.08f).toFloat(),
                fenceY - (sin(miterRad) * radius * 1.08f).toFloat(),
            )
        drawLine(
            color = primaryColor,
            start = Offset(cx, fenceY),
            end = bladeEnd,
            strokeWidth = 6f,
        )

        // Miter sweep arc
        drawArc(
            color = primaryColor.copy(alpha = 0.25f),
            startAngle = -90f,
            sweepAngle = safeMiterDeg.toFloat(),
            useCenter = true,
            topLeft = Offset(cx - radius * 0.55f, fenceY - radius * 0.55f),
            size = Size(radius * 1.1f, radius * 1.1f),
        )

        // Bevel indicator bar on left side if compound crown
        if (safeBevelDeg > 0.1) {
            val bx = size.width * 0.16f
            val by = fenceY
            val bevelLen = radius * 0.72f
            val bevelRad = (90.0 - safeBevelDeg) * PI / 180.0
            drawLine(
                color = secondaryColor,
                start = Offset(bx, by),
                end = Offset(bx + (cos(bevelRad) * bevelLen).toFloat(), by - (sin(bevelRad) * bevelLen).toFloat()),
                strokeWidth = 5f,
            )
        }
    }
}

/**
 * Stepped stair stringer or ADA ramp slope blueprint Canvas.
 */
@Composable
fun StairRampDiagramCanvas(stairResult: StairResult?, rampResult: RampResult?, modifier: Modifier = Modifier) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surfaceVariant
    val errorColor = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurfaceVariant

    val diagramDescription =
        stringResource(
            if (stairResult != null) R.string.carpentry_stair_diagram_cd else R.string.carpentry_ramp_diagram_cd,
        )

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(160.dp)
            .testTag("stair_ramp_diagram_canvas")
            .semantics {
                contentDescription = diagramDescription
            },
    ) {
        drawRect(color = surface)
        val pad = 28f
        val left = pad
        val right = size.width - pad
        val bottom = size.height - pad
        val top = pad

        // Floor baseline
        drawLine(color = onSurface, start = Offset(left, bottom), end = Offset(right, bottom), strokeWidth = 4f)

        if (stairResult != null) {
            val stepsToDraw = stairResult.riserCount.coerceIn(2, 10)
            val stepW = (right - left) / stepsToDraw
            val stepH = (bottom - top) / stepsToDraw
            val accent: Color = if (stairResult.isIrcCompliant) primaryColor else errorColor
            val path =
                Path().apply {
                    moveTo(left, bottom)
                    for (i in 0 until stepsToDraw) {
                        val x0 = left + i * stepW
                        val y0 = bottom - i * stepH
                        lineTo(x0, y0 - stepH)
                        lineTo(x0 + stepW, y0 - stepH)
                    }
                }
            drawPath(path = path, color = accent, style = Stroke(width = 5f))
            // Stringer hypotenuse throat line
            drawLine(
                color = secondaryColor,
                start = Offset(left + stepW * 0.45f, bottom),
                end = Offset(right, top + stepH * 0.45f),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
            )
        } else if (rampResult != null) {
            val accent: Color = if (rampResult.isAdaCompliant) primaryColor else errorColor
            val safeSlope = if (rampResult.slopePercent.isFinite()) rampResult.slopePercent else 0.0
            val riseFraction = (safeSlope / 14.0).toFloat().coerceIn(0.18f, 0.92f)
            val rampTopY = bottom - (bottom - top) * riseFraction
            val rampPath =
                Path().apply {
                    moveTo(left, bottom)
                    lineTo(right, rampTopY)
                    lineTo(right, bottom)
                    close()
                }
            drawPath(path = rampPath, color = accent.copy(alpha = 0.22f))
            drawLine(color = accent, start = Offset(left, bottom), end = Offset(right, rampTopY), strokeWidth = 6f)
            drawLine(
                color = tertiaryColor,
                start = Offset(right, rampTopY),
                end = Offset(right, bottom),
                strokeWidth = 3f,
            )
        }
    }
}
