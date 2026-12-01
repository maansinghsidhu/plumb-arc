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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.domain.model.LevelMode
import io.appfactory.plumbarc.ui.theme.LocalPlumbArcColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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

    Canvas(
        modifier =
            canvasModifier
                .testTag("level_vial_canvas")
                .semantics {
                    contentDescription = "Spirit level gauge in ${mode.label} mode"
                },
    ) {
        when (mode) {
            LevelMode.BULLSEYE ->
                drawBullseyeGauge(
                    roll = animatedRoll,
                    pitch = animatedPitch,
                    isLocked = isDetentLocked,
                    isHeld = isHeld,
                    vialFluid = extras.vialFluid,
                    vialBubble = extras.vialBubble,
                    bezel = extras.vialBezel,
                    plumbLaser = extras.plumbLaser,
                    brass = extras.etchedBrass,
                    detentGlow = extras.detentGlow,
                    wellColor = surfaceVariant,
                )
            LevelMode.HORIZONTAL ->
                drawLinearVial(
                    angleDeg = animatedRoll,
                    isVertical = false,
                    isLocked = isDetentLocked,
                    isHeld = isHeld,
                    vialFluid = extras.vialFluid,
                    vialBubble = extras.vialBubble,
                    bezel = extras.vialBezel,
                    brass = extras.etchedBrass,
                    detentGlow = extras.detentGlow,
                    outline = outline,
                )
            LevelMode.VERTICAL ->
                drawLinearVial(
                    angleDeg = animatedPitch,
                    isVertical = true,
                    isLocked = isDetentLocked,
                    isHeld = isHeld,
                    vialFluid = extras.vialFluid,
                    vialBubble = extras.vialBubble,
                    bezel = extras.vialBezel,
                    brass = extras.etchedBrass,
                    detentGlow = extras.detentGlow,
                    outline = outline,
                )
        }
    }
}

private fun DrawScope.drawBullseyeGauge(
    roll: Float,
    pitch: Float,
    isLocked: Boolean,
    isHeld: Boolean,
    vialFluid: Color,
    vialBubble: Color,
    bezel: Color,
    plumbLaser: Color,
    brass: Color,
    detentGlow: Color,
    wellColor: Color,
) {
    val radius = (size.minDimension / 2f) * 0.88f
    val center = Offset(size.width / 2f, size.height / 2f)

    // Machined anodized outer bezel
    drawCircle(color = bezel, radius = radius * 1.07f, center = center)
    drawCircle(
        brush =
            Brush.radialGradient(
                colors = listOf(vialFluid.copy(alpha = 0.95f), wellColor),
                center = center,
                radius = radius,
            ),
        radius = radius,
        center = center,
    )

    // Degree tick ring around bezel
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

    // Concentric reticle rings & plumb-line cyan crosshair
    drawCircle(color = plumbLaser.copy(alpha = 0.45f), radius = radius * 0.62f, center = center, style = Stroke(2f))
    drawCircle(
        color = if (isLocked) detentGlow else plumbLaser,
        radius = radius * 0.24f,
        center = center,
        style = Stroke(if (isLocked) 4f else 2.5f),
    )
    drawLine(
        color = plumbLaser.copy(alpha = 0.4f),
        start = Offset(center.x - radius * 0.8f, center.y),
        end = Offset(center.x + radius * 0.8f, center.y),
        strokeWidth = 2f,
    )
    drawLine(
        color = plumbLaser.copy(alpha = 0.4f),
        start = Offset(center.x, center.y - radius * 0.8f),
        end = Offset(center.x, center.y + radius * 0.8f),
        strokeWidth = 2f,
    )

    // Bubble position clamped within inner circle
    val maxTravel = radius * 0.68f
    var dx = (roll / 30f) * maxTravel
    var dy = (-pitch / 30f) * maxTravel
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
                        vialBubble,
                        if (isLocked) detentGlow else detentGlow.copy(alpha = 0.72f),
                    ),
                center = Offset(bubbleCenter.x - bubbleRadius * 0.28f, bubbleCenter.y - bubbleRadius * 0.28f),
                radius = bubbleRadius * 1.25f,
            ),
        radius = bubbleRadius,
        center = bubbleCenter,
    )
    drawCircle(
        color = if (isHeld) brass else bezel.copy(alpha = 0.6f),
        radius = bubbleRadius,
        center = bubbleCenter,
        style = Stroke(if (isHeld) 4f else 2.5f),
    )
}

private fun DrawScope.drawLinearVial(
    angleDeg: Float,
    isVertical: Boolean,
    isLocked: Boolean,
    isHeld: Boolean,
    vialFluid: Color,
    vialBubble: Color,
    bezel: Color,
    brass: Color,
    detentGlow: Color,
    outline: Color,
) {
    val tubeW = if (isVertical) size.width * 0.30f else size.width * 0.90f
    val tubeH = if (isVertical) size.height * 0.88f else size.height * 0.56f
    val left = (size.width - tubeW) / 2f
    val top = (size.height - tubeH) / 2f
    val corner = CornerRadius(minOf(tubeW, tubeH) / 2f)

    // Bezel frame
    drawRoundRect(
        color = bezel,
        topLeft = Offset(left - 8f, top - 8f),
        size = Size(tubeW + 16f, tubeH + 16f),
        cornerRadius = CornerRadius(corner.x + 8f),
    )
    drawRoundRect(
        color = vialFluid,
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
                colors = listOf(vialBubble, if (isLocked) detentGlow else detentGlow.copy(alpha = 0.7f)),
                center = Offset(bubblePos.x - bubbleR * 0.25f, bubblePos.y - bubbleR * 0.25f),
                radius = bubbleR * 1.3f,
            ),
        radius = bubbleR,
        center = bubblePos,
    )
    drawCircle(
        color = if (isHeld) brass else outline,
        radius = bubbleR,
        center = bubblePos,
        style = Stroke(if (isHeld) 4f else 2f),
    )

    // Hairline double center reticles
    val reticleColor = if (isLocked) detentGlow else bezel
    val offset = bubbleR * 1.15f
    if (isVertical) {
        drawLine(reticleColor, Offset(left + 6f, centerY - offset), Offset(left + tubeW - 6f, centerY - offset), 3f)
        drawLine(reticleColor, Offset(left + 6f, centerY + offset), Offset(left + tubeW - 6f, centerY + offset), 3f)
    } else {
        drawLine(reticleColor, Offset(centerX - offset, top + 6f), Offset(centerX - offset, top + tubeH - 6f), 3f)
        drawLine(reticleColor, Offset(centerX + offset, top + 6f), Offset(centerX + offset, top + tubeH - 6f), 3f)
    }
}
