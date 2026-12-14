package com.example.cashatk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val CashatkLightColorScheme = lightColorScheme(
    primary = LiquidBlue,
    onPrimary = Color.White,
    primaryContainer = PrimaryAccentTint,
    onPrimaryContainer = LiquidBlue,
    secondary = LiquidViolet,
    onSecondary = Color.White,
    secondaryContainer = SurfaceSubtle,
    onSecondaryContainer = TextPrimary,
    background = CanvasTop,
    onBackground = TextPrimary,
    surface = GlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    outlineVariant = OutlineSubtle,
    error = ExpenseRed,
    onError = Color.White
)

@Composable
fun CashatkTheme(
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val direction = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = CashatkLightColorScheme,
            content = content
        )
    }
}
