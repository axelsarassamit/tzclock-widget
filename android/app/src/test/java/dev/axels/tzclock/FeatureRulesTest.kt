package dev.axels.tzclock

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import dev.axels.tzclock.data.FeatureRules
import dev.axels.tzclock.data.WidgetOptions

class FeatureRulesTest {
    @Test fun versionsCompareNumerically() {
        assertTrue(FeatureRules.newer("v1.10.0", "1.6.0"))
        assertFalse(FeatureRules.newer("1.5.1", "1.6.0"))
        assertFalse(FeatureRules.newer("1.6.0-rc1", "1.6.0"))
        assertFalse(FeatureRules.newer("invalid", "1.6.0"))
    }
    @Test fun offsetsUseCalendarDatesAcrossDateLine() {
        val now = Instant.parse("2026-01-01T11:30:00Z")
        assertEquals(1L, FeatureRules.dayOffset(now, ZoneId.of("Pacific/Kiritimati"), ZoneId.of("Pacific/Honolulu")))
        assertEquals(2L, FeatureRules.dayOffset(now, ZoneId.of("Pacific/Kiritimati"), ZoneId.of("Etc/GMT+12")))
        assertEquals(0L, FeatureRules.dayOffset(now, ZoneId.of("Europe/Stockholm"), ZoneId.of("Europe/London")))
    }
    @Test fun formatsAndBatteryBounds() {
        assertEquals("EEEE", FeatureRules.datePattern("short", false))
        assertEquals("EEEE · d MMM", FeatureRules.datePattern("weekdayDate", true))
        assertEquals("EEE · d MMM", FeatureRules.datePattern("short", true))
        assertEquals(15L, FeatureRules.rotationMinutes(0))
        assertEquals(60L, FeatureRules.rotationMinutes(60))
    }
    @Test fun weatherCodesDoNotBecomeFakeSunshine() {
        assertEquals("Thunderstorm", FeatureRules.condition(95, true))
        assertEquals("Clear night", FeatureRules.condition(0, false))
        assertEquals("Unavailable", FeatureRules.condition(-1, true))
    }
    @Test fun photoRotationAndPausedAlbums() {
        val album = WidgetOptions(photos=listOf("a", "b"), rotationMinutes=15)
        assertEquals("a", album.photo(0))
        assertEquals("b", album.photo(900000))
        assertEquals("a", album.photo(1800000))
        assertEquals("a", album.copy(rotate=false).photo(900000))
        assertNull(WidgetOptions().photo(0))
    }
}
