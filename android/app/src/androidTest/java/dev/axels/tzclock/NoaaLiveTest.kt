package dev.axels.tzclock

import androidx.test.platform.app.InstrumentationRegistry
import dev.axels.tzclock.data.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Private runtime coordinates only; never commit a user's location. */
class NoaaLiveTest {
    @Test fun closestFreshObservationIsRetrievedAndAttributed() {
        val args=InstrumentationRegistry.getArguments()
        val lat=args.getString("weatherLat")?.toDoubleOrNull();val lon=args.getString("weatherLon")?.toDoubleOrNull()
        assumeTrue("Private weather coordinates were not supplied",lat!=null && lon!=null)
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val cacheName="noaa_live_test"
        try {
            val repository=WeatherRepository(context,cacheName=cacheName)
            val place=WeatherPlace("private-live-check","Private check",lat,lon)
            repository.refresh(place,true)
            val result=repository.cached(place.key)
            assertNotNull("No current data returned",result)
            assertEquals(result!!.sourceSummary(),"noaa",result.provider)
            assertTrue(result.distanceKm!!<=NoaaObservations.MAX_DISTANCE_KM)
            assertTrue(System.currentTimeMillis()-result.validAt in -300_000L..NoaaObservations.MAX_AGE)
            assertTrue(result.sourceSummary().contains("NOAA"))
        } finally {context.getSharedPreferences(cacheName,0).edit().clear().commit()}
    }
}
