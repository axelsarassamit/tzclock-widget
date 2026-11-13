package dev.axels.tzclock.widget
import dev.axels.tzclock.R
import dev.axels.tzclock.data.ClockAppearance

object ClockLayouts {
    fun resource(font: String,size: String,compact: Boolean=false): Int = if(compact) {
        when(ClockAppearance.font(font)) {
            "jetbrains" -> when(ClockAppearance.size(size)) {
                "small" -> R.layout.widget_clock_jetbrains_small_compact
                "large" -> R.layout.widget_clock_jetbrains_large_compact
                "extraLarge" -> R.layout.widget_clock_jetbrains_extralarge_compact
                else -> R.layout.widget_clock_jetbrains_normal_compact
            }
            "manrope" -> when(ClockAppearance.size(size)) {
                "small" -> R.layout.widget_clock_manrope_small_compact
                "large" -> R.layout.widget_clock_manrope_large_compact
                "extraLarge" -> R.layout.widget_clock_manrope_extralarge_compact
                else -> R.layout.widget_clock_manrope_normal_compact
            }
            "sans" -> when(ClockAppearance.size(size)) {
                "small" -> R.layout.widget_clock_sans_small_compact
                "large" -> R.layout.widget_clock_sans_large_compact
                "extraLarge" -> R.layout.widget_clock_sans_extralarge_compact
                else -> R.layout.widget_clock_sans_normal_compact
            }
            "serif" -> when(ClockAppearance.size(size)) {
                "small" -> R.layout.widget_clock_serif_small_compact
                "large" -> R.layout.widget_clock_serif_large_compact
                "extraLarge" -> R.layout.widget_clock_serif_extralarge_compact
                else -> R.layout.widget_clock_serif_normal_compact
            }
            else -> R.layout.widget_wide_4x2
        }
    } else {
        when(ClockAppearance.font(font)) {
            "jetbrains" -> when(ClockAppearance.size(size)) {
                "small" -> R.layout.widget_clock_jetbrains_small
                "large" -> R.layout.widget_clock_jetbrains_large
                "extraLarge" -> R.layout.widget_clock_jetbrains_extralarge
                else -> R.layout.widget_clock_jetbrains_normal
            }
            "manrope" -> when(ClockAppearance.size(size)) {
                "small" -> R.layout.widget_clock_manrope_small
                "large" -> R.layout.widget_clock_manrope_large
                "extraLarge" -> R.layout.widget_clock_manrope_extralarge
                else -> R.layout.widget_clock_manrope_normal
            }
            "sans" -> when(ClockAppearance.size(size)) {
                "small" -> R.layout.widget_clock_sans_small
                "large" -> R.layout.widget_clock_sans_large
                "extraLarge" -> R.layout.widget_clock_sans_extralarge
                else -> R.layout.widget_clock_sans_normal
            }
            "serif" -> when(ClockAppearance.size(size)) {
                "small" -> R.layout.widget_clock_serif_small
                "large" -> R.layout.widget_clock_serif_large
                "extraLarge" -> R.layout.widget_clock_serif_extralarge
                else -> R.layout.widget_clock_serif_normal
            }
            else -> R.layout.widget_wide_4x2
        }
    }
}
