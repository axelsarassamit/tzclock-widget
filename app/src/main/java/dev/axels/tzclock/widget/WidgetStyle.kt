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
    MIDNIGHT(
        "midnight",
        "Midnight Glass",
        R.drawable.widget_bg_midnight,
        0xFF6FE7D1.toInt(),
        0xFFF5F7FF.toInt(),
        0xFF9AA6C8.toInt(),
        0xFF253053.toInt(),
    ),
    DAYLIGHT(
        "daylight",
        "Daylight",
        R.drawable.widget_bg_daylight,
        0xFF0E7C7B.toInt(),
        0xFF141A26.toInt(),
        0xFF4A5371.toInt(),
        0xFFD6D1C4.toInt(),
    ),
    MONO(
        "mono",
        "Mono Slate",
        R.drawable.widget_bg_mono,
        0xFFFFFFFF.toInt(),
        0xFFE6E6E6.toInt(),
        0xFF8A8A8A.toInt(),
        0xFF2A2A2A.toInt(),
    ),
    AURORA(
        "aurora",
        "Aurora",
        R.drawable.widget_bg_aurora,
        0xFFFFFFFF.toInt(),
        0xFFF0F7FF.toInt(),
        0xFFCFE1F5.toInt(),
        0x40FFFFFF,
    ),
    PAPERCUT(
        "papercut",
        "Papercut",
        R.drawable.widget_bg_papercut,
        0xFFB23A48.toInt(),
        0xFF141A26.toInt(),
        0xFF6B6455.toInt(),
        0xFFD6C7A1.toInt(),
    );

    companion object {
        val ALL: List<WidgetStyle> = listOf(MIDNIGHT, DAYLIGHT, MONO, AURORA, PAPERCUT)
        val DEFAULT: WidgetStyle = MIDNIGHT
        fun byId(id: String?): WidgetStyle = ALL.firstOrNull { it.id == id } ?: DEFAULT
    }
}
