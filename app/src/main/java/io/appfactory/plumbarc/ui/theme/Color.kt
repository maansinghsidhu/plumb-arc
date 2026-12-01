package io.appfactory.plumbarc.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Mode — "Brushed Aluminum Billet"
val LightPrimary = Color(0xFF3F6B00)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD7F29E)
val LightOnPrimaryContainer = Color(0xFF182B00)
val LightSecondary = Color(0xFF00677B)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFC7F0F9)
val LightOnSecondaryContainer = Color(0xFF002630)
val LightTertiary = Color(0xFF8C5E14)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFBE6BE)
val LightOnTertiaryContainer = Color(0xFF2F1D00)
val LightBackground = Color(0xFFEEF0F2)
val LightOnBackground = Color(0xFF12161A)
val LightSurface = Color(0xFFF6F8FA)
val LightOnSurface = Color(0xFF12161A)
val LightSurfaceVariant = Color(0xFFDFE4EA)
val LightOnSurfaceVariant = Color(0xFF3E4852)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF1F3F6)
val LightSurfaceContainer = Color(0xFFE7EBF0)
val LightSurfaceContainerHigh = Color(0xFFDCE1E8)
val LightOutline = Color(0xFF6D7884)
val LightOutlineVariant = Color(0xFFC5CDD6)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)

// Dark Mode — "CNC Gunmetal"
val DarkPrimary = Color(0xFF84CC16)
val DarkOnPrimary = Color(0xFF132200)
val DarkPrimaryContainer = Color(0xFF243A04)
val DarkOnPrimaryContainer = Color(0xFFD7F29E)
val DarkSecondary = Color(0xFF06B6D4)
val DarkOnSecondary = Color(0xFF002830)
val DarkSecondaryContainer = Color(0xFF063B47)
val DarkOnSecondaryContainer = Color(0xFFA5F3FC)
val DarkTertiary = Color(0xFFE0A94F)
val DarkOnTertiary = Color(0xFF2A1A00)
val DarkTertiaryContainer = Color(0xFF47310A)
val DarkOnTertiaryContainer = Color(0xFFFCE5BC)
val DarkBackground = Color(0xFF101316)
val DarkOnBackground = Color(0xFFE8EDF2)
val DarkSurface = Color(0xFF151A1F)
val DarkOnSurface = Color(0xFFE8EDF2)
val DarkSurfaceVariant = Color(0xFF1E252C)
val DarkOnSurfaceVariant = Color(0xFFA6B3C0)
val DarkSurfaceContainerLowest = Color(0xFF0B0E11)
val DarkSurfaceContainerLow = Color(0xFF171C22)
val DarkSurfaceContainer = Color(0xFF1C2229)
val DarkSurfaceContainerHigh = Color(0xFF242C35)
val DarkOutline = Color(0xFF5E6B78)
val DarkOutlineVariant = Color(0xFF2E3842)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)

val PlumbArcLightColorScheme =
    lightColorScheme(
        primary = LightPrimary,
        onPrimary = LightOnPrimary,
        primaryContainer = LightPrimaryContainer,
        onPrimaryContainer = LightOnPrimaryContainer,
        secondary = LightSecondary,
        onSecondary = LightOnSecondary,
        secondaryContainer = LightSecondaryContainer,
        onSecondaryContainer = LightOnSecondaryContainer,
        tertiary = LightTertiary,
        onTertiary = LightOnTertiary,
        tertiaryContainer = LightTertiaryContainer,
        onTertiaryContainer = LightOnTertiaryContainer,
        background = LightBackground,
        onBackground = LightOnBackground,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = LightSurfaceContainerLowest,
        surfaceContainerLow = LightSurfaceContainerLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceContainerHigh,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        error = LightError,
        onError = LightOnError,
    )

val PlumbArcDarkColorScheme =
    darkColorScheme(
        primary = DarkPrimary,
        onPrimary = DarkOnPrimary,
        primaryContainer = DarkPrimaryContainer,
        onPrimaryContainer = DarkOnPrimaryContainer,
        secondary = DarkSecondary,
        onSecondary = DarkOnSecondary,
        secondaryContainer = DarkSecondaryContainer,
        onSecondaryContainer = DarkOnSecondaryContainer,
        tertiary = DarkTertiary,
        onTertiary = DarkOnTertiary,
        tertiaryContainer = DarkTertiaryContainer,
        onTertiaryContainer = DarkOnTertiaryContainer,
        background = DarkBackground,
        onBackground = DarkOnBackground,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = DarkSurfaceContainerLowest,
        surfaceContainerLow = DarkSurfaceContainerLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceContainerHigh,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        error = DarkError,
        onError = DarkOnError,
    )

@Immutable
data class PlumbArcColors(
    val vialFluid: Color,
    val vialBubble: Color,
    val vialBezel: Color,
    val plumbLaser: Color,
    val etchedBrass: Color,
    val detentGlow: Color,
)

val LightPlumbArcColors =
    PlumbArcColors(
        vialFluid = Color(0xFFD9F396),
        vialBubble = Color(0xFFFBFFF0),
        vialBezel = Color(0xFF2B323B),
        plumbLaser = Color(0xFF06B6D4),
        etchedBrass = Color(0xFFB58024),
        detentGlow = Color(0xFF84CC16),
    )

val DarkPlumbArcColors =
    PlumbArcColors(
        vialFluid = Color(0xFF284208),
        vialBubble = Color(0xFFD9FF8C),
        vialBezel = Color(0xFF39434F),
        plumbLaser = Color(0xFF22D3EE),
        etchedBrass = Color(0xFFE0A94F),
        detentGlow = Color(0xFF84CC16),
    )

val LocalPlumbArcColors = staticCompositionLocalOf { LightPlumbArcColors }
