package dev.axels.tzclock
import dev.axels.tzclock.data.*
import org.junit.Assert.*
import org.junit.Test

class WeatherPlaceTest {
    private val coordinates=WeatherCoordinates(13.7563,100.5018,1000)
    @Test fun automaticUsesLocationAndManualKeepsTimezoneCity() {
        val local=WeatherPlaces.main("Asia/Bangkok",true,coordinates,2000)
        assertEquals("Local",local.label)
        assertEquals("Local",WeatherPlaces.main("Asia/Bangkok",true,coordinates,1000+1_800_001).label)
        assertTrue(local.key.startsWith("location:"));assertEquals(13.7563,local.latitude!!,0.00001)
        val manual=WeatherPlaces.main("Asia/Bangkok",false,coordinates,2000)
        assertEquals("Asia/Bangkok",manual.key);assertNull(manual.latitude)
        assertNotEquals(local.key,manual.key)
    }
    @Test fun missingOrExpiredLocationFallsBackWithoutInventingCoordinates() {
        assertEquals("Asia/Bangkok",WeatherPlaces.main("Asia/Bangkok",true,null,2000).key)
        assertEquals("Asia/Bangkok",WeatherPlaces.main("Asia/Bangkok",true,coordinates,1000+86_400_001).key)
        assertEquals("Asia/Bangkok",WeatherPlaces.main("Asia/Bangkok",true,coordinates.copy(latitude=91.0),2000).key)
    }
}
