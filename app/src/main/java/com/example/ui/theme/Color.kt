package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.domain.model.MetroLineColor
import com.example.domain.model.ServiceCategory

// Brand & Transit Tokens
val BmtcNavy = Color(0xFF093B5C)
val BmtcTeal = Color(0xFF006D77)
val BmtcCyan = Color(0xFF4DD0E1)
val BmtcAmber = Color(0xFFFFB300)

// Service Category Colors
val OrdinaryBlue = Color(0xFF1E88E5)
val VajraRed = Color(0xFFE53935)
val VayuTeal = Color(0xFF00897B)
val FeederPurple = Color(0xFF8E24AA)

// Namma Metro Line Colors
val MetroPurple = Color(0xFF7B1FA2)
val MetroGreen = Color(0xFF2E7D32)
val MetroYellow = Color(0xFFF9A825)
val MetroPink = Color(0xFFEC407A)
val MetroBlue = Color(0xFF0288D1)
val MetroOrange = Color(0xFFFB8C00)
val MetroRed = Color(0xFFD32F2F)

// Light Surface Palette
val LightBackground = Color(0xFFF4F7FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE8EFF5)
val LightOnSurface = Color(0xFF0F1D2B)
val LightOnSurfaceVariant = Color(0xFF4C5E70)
val LightOutline = Color(0xFFCBD5E1)

// Dark Surface Palette
val DarkBackground = Color(0xFF0A1219)
val DarkSurface = Color(0xFF111C26)
val DarkSurfaceVariant = Color(0xFF1C2B3A)
val DarkOnSurface = Color(0xFFECF2F8)
val DarkOnSurfaceVariant = Color(0xFF9DB0C4)
val DarkOutline = Color(0xFF2C3F52)

// Semantic Status
val LivePulseGreen = Color(0xFF10B981)
val DelayOrange = Color(0xFFF59E0B)
val ErrorRed = Color(0xFFEF4444)

fun ServiceCategory.toComposeColor(): Color = when (this) {
    ServiceCategory.ALL -> BmtcNavy
    ServiceCategory.ORDINARY -> OrdinaryBlue
    ServiceCategory.VAJRA_AC -> VajraRed
    ServiceCategory.VAYU_VAJRA -> VayuTeal
    ServiceCategory.METRO_FEEDER -> FeederPurple
}

fun MetroLineColor.toComposeColor(): Color = when (this) {
    MetroLineColor.PURPLE -> MetroPurple
    MetroLineColor.GREEN -> MetroGreen
    MetroLineColor.YELLOW -> MetroYellow
    MetroLineColor.PINK -> MetroPink
    MetroLineColor.BLUE -> MetroBlue
    MetroLineColor.ORANGE -> MetroOrange
    MetroLineColor.RED -> MetroRed
}
