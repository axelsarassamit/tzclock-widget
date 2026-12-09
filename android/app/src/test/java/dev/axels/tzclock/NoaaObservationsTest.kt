package dev.axels.tzclock
import dev.axels.tzclock.data.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class NoaaObservationsTest {
    private val now=1_800_000_000_000L
    private fun row(id: String="NEAR",lat: Double=0.0,lon: Double=0.1,age: Long=10*60_000,wx: String?=null,cloud: String?="SCT")=JSONObject()
        .put("icaoId",id).put("name","Test station").put("lat",lat).put("lon",lon).put("temp",32.0).put("obsTime",(now-age)/1000)
        .put("wxString",wx ?: JSONObject.NULL).put("rawOb","METAR $id test")
        .put("clouds",if(cloud==null) JSONArray() else JSONArray().put(JSONObject().put("cover",cloud)))
    @Test fun closestFreshObservationWinsRegardlessOfResponseOrder() {
        val r=NoaaObservations.select(JSONArray().put(row("FARR",lon=.35,wx="RA")).put(row()),0.0,0.0,now)!!
        assertEquals("NEAR",r.stationId);assertEquals(32.0,r.celsius,0.001);assertEquals(2,r.code)
        assertEquals("Scattered clouds",r.description);assertTrue(r.distanceKm in 10.0..12.0)
    }
    @Test fun staleDistantFutureAndMissingTemperatureDoNotBecomeClear() {
        val rows=JSONArray().put(row(age=91*60_000)).put(row(lon=1.0)).put(row(age=-6*60_000)).put(row().put("temp",JSONObject.NULL))
        assertNull(NoaaObservations.select(rows,0.0,0.0,now))
        assertNull(NoaaObservations.select(JSONArray(),0.0,0.0,now))
    }
    @Test fun latestReportWinsForTheSameStation() {
        val r=NoaaObservations.select(JSONArray().put(row(age=50*60_000,wx="RA")).put(row(age=5*60_000)),0.0,0.0,now)!!
        assertEquals(2,r.code);assertEquals(now-5*60_000,r.observedAt)
    }
    @Test fun drizzleVicinityAndRecentRainRemainDistinct() {
        fun select(wx: String)=NoaaObservations.select(JSONArray().put(row(wx=wx)),0.0,0.0,now)!!
        assertEquals(51,select("-DZ").code);assertEquals("Light drizzle",select("-DZ").description)
        assertEquals(2,select("VCSH").code);assertEquals("Showers nearby",select("VCSH").description)
        assertEquals(2,select("RERA").code);assertEquals("Recent rain",select("RERA").description)
        assertEquals(95,select("TSRA").code)
    }
    @Test fun unknownWeatherAndAbsentSkyAreRejected() {
        assertNull(NoaaObservations.select(JSONArray().put(row(wx="??")),0.0,0.0,now))
        assertNull(NoaaObservations.select(JSONArray().put(row(cloud=null)),0.0,0.0,now))
        val clear=NoaaObservations.select(JSONArray().put(row(cloud=null).put("rawOb","METAR NEAR CAVOK")),0.0,0.0,now)!!
        assertEquals(0,clear.code);assertEquals("Clear",clear.description)
    }
    @Test fun zeroTemperatureIsValidButMissingCoordinatesAreNot() {
        assertEquals(0.0,NoaaObservations.select(JSONArray().put(row().put("temp",0)),0.0,0.0,now)!!.celsius,.001)
        assertNull(NoaaObservations.select(JSONArray().put(row().put("lat",JSONObject.NULL)),0.0,0.0,now))
    }
    @Test fun dateLineAndPolarQueriesStayBounded() {
        val boxes=NoaaObservations.bounds(0.0,179.9);assertEquals(2,boxes.size)
        for(b in boxes+NoaaObservations.bounds(90.0,179.0)) {
            assertTrue(b.south>=-90 && b.north<=90 && b.south<b.north)
            assertTrue(b.west>=-180 && b.east<=180 && b.west<b.east)
        }
        assertNotNull(NoaaObservations.select(JSONArray().put(row(lon=179.99)),0.0,-179.99,now))
    }
    @Test fun fullLimitResponsesFailClosedRatherThanAssumingNearest() {
        val rows=JSONArray();repeat(400){rows.put(row())}
        assertNull(NoaaObservations.select(rows,0.0,0.0,now))
    }
    @Test fun fresherStationBeatsOlderCloserStationBeyondThreshold() {
        // Station A is 11 km away (0.1 deg lon) but 85 min old (17 km penalty -> score 28)
        // Station B is 16.7 km away (0.15 deg lon) and 5 min old (1 km penalty -> score 17.7)
        val oldCloser = row(id = "OLD1", lon = 0.1, age = 85 * 60_000L)
        val freshNearby = row(id = "FRSH", lon = 0.15, age = 5 * 60_000L)
        val selected = NoaaObservations.select(JSONArray().put(oldCloser).put(freshNearby), 0.0, 0.0, now)!!
        assertEquals("FRSH", selected.stationId)
    }
    @Test fun rawMetarCloudGroupsPopulateConditionWhenCloudsArrayEmpty() {
        val few = row(id = "FEWS", cloud = null).put("rawOb", "METAR FEWS 090800Z FEW025 30/22 Q1012")
        val bkn = row(id = "BKNS", cloud = null).put("rawOb", "METAR BKNS 090800Z BKN015 28/24 Q1010")
        val ovc = row(id = "OVCS", cloud = null).put("rawOb", "METAR OVCS 090800Z FEW010 OVC020 26/24 Q1009")
        assertEquals(1, NoaaObservations.select(JSONArray().put(few), 0.0, 0.0, now)!!.code)
        assertEquals("Mostly cloudy", NoaaObservations.select(JSONArray().put(bkn), 0.0, 0.0, now)!!.description)
        assertEquals("Overcast", NoaaObservations.select(JSONArray().put(ovc), 0.0, 0.0, now)!!.description)
    }
}
