package io.appfactory.plumbarc.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.domain.model.LevelMode
import io.appfactory.plumbarc.ui.theme.LocalPlumbArcColors
import io.appfactory.plumbarc.ui.theme.PlumbArcColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class VialDrawSpec(
    val roll: Float,
    val pitch: Float,
    val isLocked: Boolean,
    val isHeld: Boolean,
    val extras: PlumbArcColors,
    val surfaceAccent: Color,
)

/**
 * Signature interactive Canvas Dual-Axis Liquid Vial & 360° Bullseye Tilt Gauge
 * with spring-damped bubble physics, brushed bezel rings, and chartreuse detent glow.
 */
@Composable
fun LevelVialCanvas(
    mode: LevelMode,
    rollDeg: Double,
    pitchDeg: Double,
    isDetentLocked: Boolean,
    isHeld: Boolean,
    modifier: Modifier = Modifier,
) {
    val extras = LocalPlumbArcColors.current
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val animatedRoll by animateFloatAsState(
        targetValue = rollDeg.toFloat().coerceIn(-45f, 45f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "vialRoll",
    )
    val animatedPitch by animateFloatAsState(
        targetValue = pitchDeg.toFloat().coerceIn(-45f, 45f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "vialPitch",
    )

    val canvasModifier =
        when (mode) {
            LevelMode.BULLSEYE -> modifier.fillMaxWidth().aspectRatio(1.15f)
            LevelMode.HORIZONTAL -> modifier.fillMaxWidth().height(150.dp)
            LevelMode.VERTICAL -> modifier.fillMaxWidth().height(220.dp)
        }

    val modeName = stringResource(mode.labelRes)
    val gaugeContentDescription = stringResource(R.string.level_vial_cd_format, modeName)

    Canvas(
        modifier =
        canvasModifier
            .testTag("level_vial_canvas")
            .semantics {
                contentDescription = gaugeContentDescription
            },
    ) {
        val spec =
            VialDrawSpec(
                roll = animatedRoll,
                pitch = animatedPitch,
                isLocked = isDetentLocked,
                isHeld = isHeld,
                extras = extras,
                surfaceAccent = if (mode == LevelMode.BULLSEYE) surfaceVariant else outline,
            )
        when (mode) {
            LevelMode.BULLSEYE -> drawBullseyeGauge(spec)
            LevelMode.HORIZONTAL -> drawLinearVial(spec, isVertical = false)
            LevelMode.VERTICAL -> drawLinearVial(spec, isVertical = true)
        }
    }
}

private fun DrawScope.drawBullseyeGauge(spec: VialDrawSpec) {
    val extras = spec.extras
    val radius = (size.minDimension / 2f) * 0.88f
    val center = Offset(size.width / 2f, size.height / 2f)

    drawCircle(color = extras.vialBezel, radius = radius * 1.07f, center = center)
    drawCircle(
        brush =
        Brush.radialGradient(
            colors = listOf(extras.vialFluid.copy(alpha = 0.95f), spec.surfaceAccent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )

    drawDegreeTicks(center = center, radius = radius, brass = extras.etchedBrass)

    drawCircle(
        color = extras.plumbLaser.copy(alpha = 0.45f),
        radius = radius * 0.62f,
        center = center,
        style = Stroke(2f),
    )
    drawCircle(
        color = if (spec.isLocked) extras.detentGlow else extras.plumbLaser,
        radius = radius * 0.24f,
        center = center,
        style = Stroke(if (spec.isLocked) 4f else 2.5f),
    )
    drawLine(
        color = extras.plumbLaser.copy(alpha = 0.4f),
        start = Offset(center.x - radius * 0.8f, center.y),
        end = Offset(center.x + radius * 0.8f, center.y),
        strokeWidth = 2f,
    )
    drawLine(
        color = extras.plumbLaser.copy(alpha = 0.4f),
        start = Offset(center.x, center.y - radius * 0.8f),
        end = Offset(center.x, center.y + radius * 0.8f),
        strokeWidth = 2f,
    )

    val maxTravel = radius * 0.68f
    var dx = (spec.roll / 30f) * maxTravel
    var dy = (-spec.pitch / 30f) * maxTravel
    val dist = hypot(dx, dy)
    if (dist > maxTravel && dist > 0f) {
        val scale = maxTravel / dist
        dx *= scale
        dy *= scale
    }
    val bubbleCenter = Offset(center.x + dx, center.y + dy)
    val bubbleRadius = radius * 0.19f

    drawCircle(
        brush =
        Brush.radialGradient(
            colors =
            listOf(
                extras.vialBubble,
                if (spec.isLocked) extras.detentGlow else extras.detentGlow.copy(alpha = 0.72f),
            ),
            center = Offset(bubbleCenter.x - bubbleRadius * 0.28f, bubbleCenter.y - bubbleRadius * 0.28f),
            radius = bubbleRadius * 1.25f,
        ),
        radius = bubbleRadius,
        center = bubbleCenter,
    )
    drawCircle(
        color = if (spec.isHeld) extras.etchedBrass else extras.vialBezel.copy(alpha = 0.6f),
        radius = bubbleRadius,
        center = bubbleCenter,
        style = Stroke(if (spec.isHeld) 4f else 2.5f),
    )
}

private fun DrawScope.drawDegreeTicks(center: Offset, radius: Float, brass: Color) {
    for (deg in 0 until 360 step 15) {
        val rad = deg * PI / 180.0
        val isMajor = deg % 45 == 0
        val inner = radius * if (isMajor) 0.86f else 0.92f
        val outer = radius * 0.99f
        drawLine(
            color = if (isMajor) brass else brass.copy(alpha = 0.55f),
            start = Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat()),
            end = Offset(center.x + (cos(rad) * outer).toFloat(), center.y + (sin(rad) * outer).toFloat()),
            strokeWidth = if (isMajor) 3f else 1.5f,
        )
    }
}

private fun DrawScope.drawLinearVial(spec: VialDrawSpec, isVertical: Boolean) {
    val extras = spec.extras
    val angleDeg = if (isVertical) spec.pitch else spec.roll
    val tubeW = if (isVertical) size.width * 0.30f else size.width * 0.90f
    val tubeH = if (isVertical) size.height * 0.88f else size.height * 0.56f
    val left = (size.width - tubeW) / 2f
    val top = (size.height - tubeH) / 2f
    val corner = CornerRadius(minOf(tubeW, tubeH) / 2f)

    drawRoundRect(
        color = extras.vialBezel,
        topLeft = Offset(left - 8f, top - 8f),
        size = Size(tubeW + 16f, tubeH + 16f),
        cornerRadius = CornerRadius(corner.x + 8f),
    )
    drawRoundRect(
        color = extras.vialFluid,
        topLeft = Offset(left, top),
        size = Size(tubeW, tubeH),
        cornerRadius = corner,
    )

    val norm = (angleDeg / 35f).coerceIn(-1f, 1f)
    val centerX = left + tubeW / 2f
    val centerY = top + tubeH / 2f

    val bubblePos =
        if (isVertical) {
            val travel = (tubeH / 2f) * 0.68f
            Offset(centerX, centerY - norm * travel)
        } else {
            val travel = (tubeW / 2f) * 0.68f
            Offset(centerX + norm * travel, centerY)
        }
    val bubbleR = minOf(tubeW, tubeH) * 0.38f

    drawCircle(
        brush =
        Brush.radialGradient(
            colors =
            listOf(
                extras.vialBubble,
                if (spec.isLocked) extras.detentGlow else extras.detentGlow.copy(alpha = 0.7f),
            ),
            center = Offset(bubblePos.x - bubbleR * 0.25f, bubblePos.y - bubbleR * 0.25f),
            radius = bubbleR * 1.3f,
        ),
        radius = bubbleR,
        center = bubblePos,
    )
    drawCircle(
        color = if (spec.isHeld) extras.etchedBrass else spec.surfaceAccent,
        radius = bubbleR,
        center = bubblePos,
        style = Stroke(if (spec.isHeld) 4f else 2f),
    )

    val reticleColor = if (spec.isLocked) extras.detentGlow else extras.etchedBrass
    val offset = bubbleR * 1.15f
    if (isVertical) {
        drawLine(reticleColor, Offset(left + 6f, centerY - offset), Offset(left + tubeW - 6f, centerY - offset), 3f)
        drawLine(reticleColor, Offset(left + 6f, centerY + offset), Offset(left + tubeW - 6f, centerY + offset), 3f)
    } else {
        drawLine(reticleColor, Offset(centerX - offset, top + 6f), Offset(centerX - offset, top + tubeH - 6f), 3f)
        drawLine(reticleColor, Offset(centerX + offset, top + 6f), Offset(centerX + offset, top + tubeH - 6f), 3f)
    }
}
