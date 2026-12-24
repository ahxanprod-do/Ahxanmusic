package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF060A11)
val ObsidianSurface = Color(0xFF0E141F)
val ObsidianCard = Color(0xFF131A26)
val GlassWhiteTint = Color(0x18FFFFFF)
val GlassHighlight = Color(0x38FFFFFF)
val GlassBorderDark = Color(0x28FFFFFF)

val AhxanCyan = Color(0xFF7DD3FC)
val AhxanCyanBright = Color(0xFF38BDF8)
val AhxanBlue = Color(0xFF0EA5E9)
val AhxanDeepBlue = Color(0xFF1D4ED8)
val AhxanRed = Color(0xFFEF4444)
val AhxanRedLive = Color(0xFFDC2626)

val EmeraldAccent = Color(0xFF34D399)
val SunsetGoldAccent = Color(0xFFFBBF24)

val TextPrimaryDark = Color(0xFFF8FAFC)
val TextSecondaryDark = Color(0xFF94A3B8)
val TextMutedDark = Color(0xFF64748B)

val LightBg = Color(0xFFF2F6FC)
val LightSurface = Color(0xFFFFFFFF)
val LightCard = Color(0xFFE8EEF7)
val TextPrimaryLight = Color(0xFF0F172A)
val TextSecondaryLight = Color(0xFF475569)

enum class ThemeAccent(val label: String, val primary: Color, val secondary: Color) {
    DEFAULT("Cyan", AhxanCyan, AhxanBlue),
    OCEAN("Ocean Blue", Color(0xFF60A5FA), AhxanDeepBlue),
    CRIMSON("Crimson", Color(0xFFFB7185), AhxanRed),
    EMERALD("Emerald", EmeraldAccent, Color(0xFF059669)),
    GOLD("Sunset Gold", SunsetGoldAccent, Color(0xFFF59E0B));

    companion object {
        fun fromKey(key: String?): ThemeAccent =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: DEFAULT
    }
}
