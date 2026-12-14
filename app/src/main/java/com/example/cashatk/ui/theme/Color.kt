package com.example.cashatk.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val LiquidBlue = Color(0xFF2563EB)
val LiquidViolet = Color(0xFF4F46E5)
val IncomeGreen = Color(0xFF10B981)
val ExpenseRed = Color(0xFFF43F5E)

val CanvasTop = Color(0xFFF6F8FC)
val CanvasBottom = Color(0xFFEDF1F8)
val GlassSurface = Color(0xE0FFFFFF)
val GlassSurfaceStrong = Color(0xEBFFFFFF)
val GlassBorder = Color(0xFFFFFFFF)
val SurfaceSubtle = Color(0xFFF8FAFC)
val OutlineSubtle = Color(0xFFE2E8F0)

val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF64748B)
val TextMuted = Color(0xFF94A3B8)

val PrimaryAccentTint = Color(0x142563EB)
val IncomeTint = Color(0x1410B981)
val IncomeBorder = Color(0x3310B981)
val ExpenseTint = Color(0x12F43F5E)
val ExpenseBorder = Color(0x30F43F5E)

val LiquidPrimaryBrush = Brush.linearGradient(
    colors = listOf(LiquidBlue, LiquidViolet)
)

val LiquidCanvasBrush = Brush.verticalGradient(
    colors = listOf(CanvasTop, CanvasBottom)
)
