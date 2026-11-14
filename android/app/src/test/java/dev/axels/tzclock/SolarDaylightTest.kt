package dev.axels.tzclock
import dev.axels.tzclock.data.SolarDaylight
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test
class SolarDaylightTest {
    private fun t(s: String)=Instant.parse(s).toEpochMilli()
    @Test fun dayAndNightFollowPositionAndUtc() {
        assertTrue(SolarDaylight.isDay(13.75,100.5,t("2026-11-14T05:00:00Z")))
        assertFalse(SolarDaylight.isDay(13.75,100.5,t("2026-11-14T17:00:00Z")))
        assertFalse(SolarDaylight.isDay(59.3,18.06,t("2026-11-14T05:00:00Z")))
    }
    @Test fun polarDayAndNightAreHandled() {
        assertTrue(SolarDaylight.isDay(89.0,0.0,t("2026-06-21T00:00:00Z")))
        assertFalse(SolarDaylight.isDay(89.0,0.0,t("2026-12-21T12:00:00Z")))
    }
}
