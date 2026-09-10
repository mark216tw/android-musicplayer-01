package com.miniplayer.app.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class PresetColor(
    val label: String,
    val hue: Float,
    val seed: Color,
) {
    CORAL("珊瑚橘", 10f, Color(0xFFFF6B4A)),
    YELLOW("亮黃", 45f, Color(0xFFF5B700)),
    MINT("薄荷綠", 160f, Color(0xFF19B887)),
    BLUE("天空藍", 212f, Color(0xFF268CFF)),
    PURPLE("葡萄紫", 260f, Color(0xFF8057D9)),
    PINK("桃紅", 333f, Color(0xFFEC4C91)),
}

data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val preset: PresetColor? = PresetColor.CORAL,
    val customHue: Float = PresetColor.CORAL.hue,
) {
    val hue: Float get() = preset?.hue ?: customHue
}
