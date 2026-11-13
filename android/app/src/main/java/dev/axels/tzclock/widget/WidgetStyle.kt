package dev.axels.tzclock.widget

import dev.axels.tzclock.R

/**
 * A widget visual style. Each entry carries the background drawable plus the
 * three colour tokens (accent, primary, muted, divider) that get pushed into
 * the widget at render time. Colours are literal integers so a style stays
 * readable even if the app's day/night resources get re-skinned later.
 */
enum class WidgetStyle(
    val id: String,
    val label: String,
    val bgRes: Int,
    val accent: Int,
    val textPrimary: Int,
    val textMuted: Int,
    val divider: Int,
) {
    PHOTO("photo", "Photo Album Background", R.drawable.widget_bg_midnight, 0xFF6FE7D1.toInt(), 0xFFFFFFFF.toInt(), 0xFFE1EBF5.toInt(), 0x38FFFFFF),
    WEATHER("weather", "Live Visual Weather", R.drawable.widget_bg_midnight, 0xFFFFD166.toInt(), 0xFFFFFFFF.toInt(), 0xFFA2C2E8.toInt(), 0x40A2C2E8),
    MIDNIGHT(
        "midnight",
        "Midnight Glass",
        R.drawable.widget_bg_midnight,
        0xFF69E5D1.toInt(),
        0xFFF6F8FF.toInt(),
        0xFFA8B4CA.toInt(),
        0xFF293656.toInt(),
    ),
    DAYLIGHT(
        "daylight",
        "Porcelain Daylight",
        R.drawable.widget_bg_daylight,
        0xFF087E83.toInt(),
        0xFF17212D.toInt(),
        0xFF60717E.toInt(),
        0xFFD7DDE0.toInt(),
    ),
    MONO(
        "mono",
        "Mono Graphite",
        R.drawable.widget_bg_mono,
        0xFFF5F5F4.toInt(),
        0xFFF5F5F4.toInt(),
        0xFFA7ADB5.toInt(),
        0xFF343A42.toInt(),
    ),
    AURORA(
        "aurora",
        "Aurora Night",
        R.drawable.widget_bg_aurora,
        0xFF8CEBFF.toInt(),
        0xFFEFF5FF.toInt(),
        0xFFB6A7FF.toInt(),
        0xFF414E78.toInt(),
    ),
    PAPERCUT(
        "papercut",
        "Warm Paper",
        R.drawable.widget_bg_papercut,
        0xFF9D4E45.toInt(),
        0xFF2A2927.toInt(),
        0xFF776F67.toInt(),
        0xFFD6C7B3.toInt(),
    );

    companion object {
        val ALL: List<WidgetStyle> = listOf(MIDNIGHT, DAYLIGHT, MONO, AURORA, PAPERCUT, PHOTO, WEATHER)
        val DEFAULT: WidgetStyle = MIDNIGHT
        fun byId(id: String?): WidgetStyle = ALL.firstOrNull { it.id == id } ?: DEFAULT
    }
}
