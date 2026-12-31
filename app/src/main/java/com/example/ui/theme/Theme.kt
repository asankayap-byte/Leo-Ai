package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LeoExtendedColors(
    val accentSapphire: Color,
    val accentIris: Color,
    val accentAmber: Color,
    val liveEndRed: Color,
    val liveActiveGreen: Color,
    val liveActiveContainer: Color,
    val onLiveActiveContainer: Color,
    val subtleDivider: Color,
    val codeBackground: Color,
    val userBubbleBackground: Color,
    val userBubbleText: Color
) {
    val brandGradient: Brush
        get() = Brush.linearGradient(
            listOf(accentSapphire, accentIris, accentAmber)
        )
}

val LocalLeoColors = staticCompositionLocalOf {
    LeoExtendedColors(
        accentSapphire = LeoSapphire,
        accentIris = LeoIris,
        accentAmber = LeoAmber,
        liveEndRed = LeoCoral,
        liveActiveGreen = LeoEmerald,
        liveActiveContainer = Color(0xFFE6F7F0),
        onLiveActiveContainer = Color(0xFF0E4D35),
        subtleDivider = FrostOutlineSubtle,
        codeBackground = FrostSurface,
        userBubbleBackground = LightPrimaryContainer,
        userBubbleText = LightInk
    )
}

private val LeoLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = PureWhiteCanvas,
    onBackground = LightInk,
    surface = PureWhiteCanvas,
    onSurface = LightInk,
    surfaceVariant = FrostSurfaceHigh,
    onSurfaceVariant = LightInkSecondary,
    surfaceContainerLowest = PureWhiteCanvas,
    surfaceContainerLow = FrostSurface,
    surfaceContainer = FrostSurface,
    surfaceContainerHigh = FrostSurfaceHigh,
    surfaceContainerHighest = FrostSurfaceHighest,
    outline = FrostOutline,
    outlineVariant = FrostOutlineSubtle,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = OnLightErrorContainer
)

private val LeoDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF0B1C52),
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = Color(0xFF1F124C),
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF311F00),
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = Color(0xFF0A0D12),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = DarkError,
    onError = Color(0xFF420D0D),
    errorContainer = DarkErrorContainer,
    onErrorContainer = OnDarkErrorContainer
)

val LeoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

enum class ThemeMode(val label: String) {
    LIGHT("Clean White"),
    DARK("Midnight"),
    SYSTEM("System")
}

@Composable
fun LeoAiTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) LeoDarkColorScheme else LeoLightColorScheme
    val extendedColors = if (useDark) {
        LeoExtendedColors(
            accentSapphire = Color(0xFF6B92FF),
            accentIris = Color(0xFF9F88FF),
            accentAmber = LeoAmberBright,
            liveEndRed = Color(0xFFFF6B6B),
            liveActiveGreen = Color(0xFF4ED19C),
            liveActiveContainer = Color(0xFF133326),
            onLiveActiveContainer = Color(0xFFBDF2DB),
            subtleDivider = DarkOutlineSubtle,
            codeBackground = Color(0xFF11161E),
            userBubbleBackground = DarkPrimaryContainer,
            userBubbleText = DarkInk
        )
    } else {
        LeoExtendedColors(
            accentSapphire = LeoSapphire,
            accentIris = LeoIris,
            accentAmber = LeoAmber,
            liveEndRed = LeoCoral,
            liveActiveGreen = LeoEmerald,
            liveActiveContainer = Color(0xFFE6F7F0),
            onLiveActiveContainer = Color(0xFF0E4D35),
            subtleDivider = FrostOutlineSubtle,
            codeBackground = FrostSurface,
            userBubbleBackground = LightPrimaryContainer,
            userBubbleText = LightInk
        )
    }

    CompositionLocalProvider(LocalLeoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LeoTypography,
            shapes = LeoShapes,
            content = content
        )
    }
}
