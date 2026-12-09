package dev.axels.tzclock

import dev.axels.tzclock.data.SkyPhase
import dev.axels.tzclock.data.SolarDaylight
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class SolarDaylightTest {
    private fun t(s: String) = Instant.parse(s).toEpochMilli()

    @Test fun dayAndNightFollowPositionAndUtc() {
        assertTrue(SolarDaylight.isDay(13.75, 100.5, t("2026-11-14T05:00:00Z")))
        assertFalse(SolarDaylight.isDay(13.75, 100.5, t("2026-11-14T17:00:00Z")))
        assertFalse(SolarDaylight.isDay(59.3, 18.06, t("2026-11-14T05:00:00Z")))
    }

    @Test fun polarDayAndNightAreHandled() {
        assertTrue(SolarDaylight.isDay(89.0, 0.0, t("2026-06-21T00:00:00Z")))
        assertFalse(SolarDaylight.isDay(89.0, 0.0, t("2026-12-21T12:00:00Z")))
        assertEquals(SkyPhase.DAY, SolarDaylight.phase(89.0, 0.0, t("2026-06-21T00:00:00Z")))
        assertEquals(SkyPhase.NIGHT, SolarDaylight.phase(89.0, 0.0, t("2026-12-21T12:00:00Z")))
    }

    @Test fun fourSkyPhasesTransitionAcrossBangkokSolarDay() {
        // Bangkok (13.7563, 100.5018) on 2026-03-20 (equinox):
        // Sunrise ~06:22 ICT (23:22Z prev day), solar noon ~12:25 ICT (05:25Z), sunset ~18:28 ICT (11:28Z)
        val lat = 13.7563
        val lon = 100.5018
        assertEquals(SkyPhase.DAWN, SolarDaylight.phase(lat, lon, t("2026-03-19T23:25:00Z")))
        assertEquals(SkyPhase.DAY, SolarDaylight.phase(lat, lon, t("2026-03-20T05:25:00Z")))
        assertEquals(SkyPhase.DUSK, SolarDaylight.phase(lat, lon, t("2026-03-20T11:25:00Z")))
        assertEquals(SkyPhase.NIGHT, SolarDaylight.phase(lat, lon, t("2026-03-20T16:00:00Z")))
    }

    @Test fun skyPhaseHelpersMatchDaylightAndTwilight() {
        assertTrue(SkyPhase.DAWN.isDaylight)
        assertTrue(SkyPhase.DAWN.isTwilight)
        assertTrue(SkyPhase.DAY.isDaylight)
        assertFalse(SkyPhase.DAY.isTwilight)
        assertTrue(SkyPhase.DUSK.isDaylight)
        assertTrue(SkyPhase.DUSK.isTwilight)
        assertFalse(SkyPhase.NIGHT.isDaylight)
        assertFalse(SkyPhase.NIGHT.isTwilight)
        assertEquals(SkyPhase.DUSK, SkyPhase.byId("dusk"))
        assertNull(SkyPhase.byId("unknown"))
    }
}
