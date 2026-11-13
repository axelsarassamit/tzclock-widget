package dev.axels.tzclock
import dev.axels.tzclock.data.ClockAppearance
import org.junit.Assert.*
import org.junit.Test

class ClockAppearanceTest {
    @Test fun weatherBadgeModesAndMissingData() {
        assertEquals("🌧 33°C (Rainy)",ClockAppearance.badge("condition","🌧","33°C","Rain"))
        assertEquals("🌧 33°C",ClockAppearance.badge("compact","🌧","33°C","Rain"))
        assertEquals("33°C",ClockAppearance.badge("temperature","🌧","33°C","Rain"))
        assertEquals("",ClockAppearance.badge("hidden","🌧","33°C","Rain"))
        assertEquals("Weather unavailable",ClockAppearance.badge("condition","",null,null))
    }
    @Test fun unknownOptionsKeepExistingDefaults() {
        assertEquals("jetbrains",ClockAppearance.font("bad"))
        assertEquals("normal",ClockAppearance.size("bad"))
        assertEquals("compact",ClockAppearance.weather("bad"))
        assertEquals("serif",ClockAppearance.font("serif"))
        assertEquals("extraLarge",ClockAppearance.size("extraLarge"))
        assertEquals(200,ClockAppearance.sizeSp("extraLarge"))
    }
}
