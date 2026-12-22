package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Primary Emerald & Clinical Palette
val EmeraldPrimaryDay = Color(0xFF059669)
val EmeraldDeepDay = Color(0xFF064E3B)
val EmeraldSoftDay = Color(0xFFD1FAE5)
val TealAccentDay = Color(0xFF0D9488)

val EmeraldPrimaryNight = Color(0xFF34D399)
val EmeraldDeepNight = Color(0xFF065F46)
val EmeraldSoftNight = Color(0xFF0B3B2E)
val TealAccentNight = Color(0xFF2DD4BF)

// Backgrounds & 3D Surfaces
val DayBackground = Color(0xFFF2FAF6)
val DaySurface = Color(0xFFFFFFFF)
val DaySurfaceVariant = Color(0xFFE6F4EE)
val DayInk = Color(0xFF0F172A)
val DayMuted = Color(0xFF475569)

val NightBackground = Color(0xFF071117)
val NightSurface = Color(0xFF0E1D26)
val NightSurfaceVariant = Color(0xFF152A36)
val NightInk = Color(0xFFF1F5F9)
val NightMuted = Color(0xFF94A3B8)

// Department & Clinical Status Accents
val IpdBlueDay = Color(0xFF0284C7)
val IpdBlueNight = Color(0xFF38BDF8)
val OtAmberDay = Color(0xFFD97706)
val OtAmberNight = Color(0xFFFBBF24)
val EmergencyRoseDay = Color(0xFFE11D48)
val EmergencyRoseNight = Color(0xFFFB7185)
val BirthVioletDay = Color(0xFF7C3AED)
val BirthVioletNight = Color(0xFFA78BFA)
val DischargeTealDay = Color(0xFF0F766E)
val DischargeTealNight = Color(0xFF2DD4BF)

@Immutable
data class MnhSemanticColors(
    val isDark: Boolean,
    val emerald: Color,
    val emeraldDeep: Color,
    val emeraldContainer: Color,
    val ipdBlue: Color,
    val otAmber: Color,
    val emergencyRed: Color,
    val birthViolet: Color,
    val dischargeTeal: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val cardShadow: Color,
    val darkUnderline: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
)

val DayMnhColors = MnhSemanticColors(
    isDark = false,
    emerald = EmeraldPrimaryDay,
    emeraldDeep = EmeraldDeepDay,
    emeraldContainer = EmeraldSoftDay,
    ipdBlue = IpdBlueDay,
    otAmber = OtAmberDay,
    emergencyRed = EmergencyRoseDay,
    birthViolet = BirthVioletDay,
    dischargeTeal = DischargeTealDay,
    cardSurface = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF8FFFC),
    cardBorder = Color(0xFFCCEADF),
    cardShadow = Color(0x26064E3B),
    darkUnderline = Color(0xFF0F172A),
    gradientStart = Color(0xFF047857),
    gradientEnd = Color(0xFF0F766E),
)

val NightMnhColors = MnhSemanticColors(
    isDark = true,
    emerald = EmeraldPrimaryNight,
    emeraldDeep = EmeraldDeepNight,
    emeraldContainer = EmeraldSoftNight,
    ipdBlue = IpdBlueNight,
    otAmber = OtAmberNight,
    emergencyRed = EmergencyRoseNight,
    birthViolet = BirthVioletNight,
    dischargeTeal = DischargeTealNight,
    cardSurface = Color(0xFF10222C),
    cardElevated = Color(0xFF162D3B),
    cardBorder = Color(0xFF234759),
    cardShadow = Color(0x66000000),
    darkUnderline = Color(0xFF34D399),
    gradientStart = Color(0xFF064E3B),
    gradientEnd = Color(0xFF0F293A),
)

val LocalMnhColors = staticCompositionLocalOf { DayMnhColors }
