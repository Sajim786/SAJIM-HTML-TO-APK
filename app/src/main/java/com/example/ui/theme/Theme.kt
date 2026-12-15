package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SajimExtendedColors(
    val border: Color,
    val shadow: Color,
    val resultAccent: Color,
    val softSuccessSurface: Color,
    val softErrorSurface: Color,
    val dashedDivider: Color
)

val LocalSajimColors = staticCompositionLocalOf {
    SajimExtendedColors(
        border = InkBlackLight,
        shadow = InkBlackLight,
        resultAccent = EmeraldResultLight,
        softSuccessSurface = SoftSuccessSurfaceLight,
        softErrorSurface = SoftErrorSurfaceLight,
        dashedDivider = StoneMutedLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TerracottaAccentLight,
    onPrimary = OnAccentLight,
    secondary = EmeraldResultLight,
    onSecondary = OnResultLight,
    background = PaperBgLight,
    onBackground = InkBlackLight,
    surface = CardIvoryLight,
    onSurface = InkBlackLight,
    surfaceVariant = PaperBgLight,
    onSurfaceVariant = StoneMutedLight,
    outline = InkBlackLight,
    error = TerracottaAccentLight,
    onError = OnAccentLight
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralAccentDark,
    onPrimary = OnAccentDark,
    secondary = MintResultDark,
    onSecondary = OnResultDark,
    background = CharcoalBgDark,
    onBackground = CreamInkDark,
    surface = CardSlateDark,
    onSurface = CreamInkDark,
    surfaceVariant = CharcoalBgDark,
    onSurfaceVariant = SandMutedDark,
    outline = CreamInkDark,
    error = CoralAccentDark,
    onError = OnAccentDark
)

private val LightExtendedColors = SajimExtendedColors(
    border = InkBlackLight,
    shadow = InkBlackLight,
    resultAccent = EmeraldResultLight,
    softSuccessSurface = SoftSuccessSurfaceLight,
    softErrorSurface = SoftErrorSurfaceLight,
    dashedDivider = StoneMutedLight
)

private val DarkExtendedColors = SajimExtendedColors(
    border = CreamInkDark,
    shadow = Color(0xFF0E0D0B),
    resultAccent = MintResultDark,
    softSuccessSurface = SoftSuccessSurfaceDark,
    softErrorSurface = SoftErrorSurfaceDark,
    dashedDivider = SandMutedDark
)

val SajimShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun SajimToolsTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalSajimColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SajimTypography,
            shapes = SajimShapes,
            content = content
        )
    }
}
