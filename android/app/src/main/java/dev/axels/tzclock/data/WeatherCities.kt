package dev.axels.tzclock.data

import android.content.Context
import org.json.JSONObject

/**
 * In-memory cached lookup of representative IANA timezone coordinates with
 * legacy IANA alias normalization. Avoids re-reading assets on every refresh
 * or widget render while keeping exact coordinates for solar sky and weather.
 */
object WeatherCities {

    private val aliases: Map<String, String> = mapOf(
        "Asia/Calcutta" to "Asia/Kolkata",
        "Asia/Saigon" to "Asia/Ho_Chi_Minh",
        "Asia/Katmandu" to "Asia/Kathmandu",
        "Asia/Rangoon" to "Asia/Yangon",
        "Asia/Ujung_Pandang" to "Asia/Makassar",
        "Asia/Chongqing" to "Asia/Shanghai",
        "Asia/Chungking" to "Asia/Shanghai",
        "Asia/Harbin" to "Asia/Shanghai",
        "Asia/Macao" to "Asia/Macau",
        "Asia/Tel_Aviv" to "Asia/Jerusalem",
        "Asia/Thimbu" to "Asia/Thimphu",
        "Asia/Dacca" to "Asia/Dhaka",
        "Asia/Ashkhabad" to "Asia/Ashgabat",
        "Europe/Kiev" to "Europe/Kyiv",
        "Europe/Belfast" to "Europe/London",
        "Europe/Zaporozhye" to "Europe/Kyiv",
        "Europe/Uzhgorod" to "Europe/Kyiv",
        "America/Argentina/Buenos_Aires" to "America/Buenos_Aires",
        "America/Montreal" to "America/Toronto",
        "America/Indianapolis" to "America/Indiana/Indianapolis",
        "America/Louisville" to "America/Kentucky/Louisville",
        "Australia/ACT" to "Australia/Sydney",
        "Australia/Canberra" to "Australia/Sydney",
        "Australia/NSW" to "Australia/Sydney",
        "Australia/Victoria" to "Australia/Melbourne",
        "Australia/Queensland" to "Australia/Brisbane",
        "Australia/South" to "Australia/Adelaide",
        "Australia/West" to "Australia/Perth",
        "Australia/North" to "Australia/Darwin",
        "Australia/Tasmania" to "Australia/Hobart",
        "US/Eastern" to "America/New_York",
        "US/Central" to "America/Chicago",
        "US/Mountain" to "America/Denver",
        "US/Pacific" to "America/Los_Angeles",
        "US/Alaska" to "America/Anchorage",
        "US/Hawaii" to "Pacific/Honolulu",
        "US/Arizona" to "America/Phoenix",
        "Canada/Eastern" to "America/Toronto",
        "Canada/Central" to "America/Winnipeg",
        "Canada/Mountain" to "America/Edmonton",
        "Canada/Pacific" to "America/Vancouver",
        "Canada/Atlantic" to "America/Halifax",
        "Brazil/East" to "America/Sao_Paulo",
        "Mexico/General" to "America/Mexico_City",
        "Japan" to "Asia/Tokyo",
        "ROK" to "Asia/Seoul",
        "PRC" to "Asia/Shanghai",
        "Singapore" to "Asia/Singapore",
        "Hongkong" to "Asia/Hong_Kong",
        "GB" to "Europe/London",
        "GB-Eire" to "Europe/London",
        "Eire" to "Europe/Dublin",
        "Portugal" to "Europe/Lisbon",
        "Poland" to "Europe/Warsaw",
        "Turkey" to "Europe/Istanbul",
        "Egypt" to "Africa/Cairo",
        "NZ" to "Pacific/Auckland",
        "Iceland" to "Atlantic/Reykjavik",
    )

    @Volatile
    private var cachedMap: Map<String, Pair<Double, Double>>? = null

    fun normalizeZone(zone: String): String = aliases[zone] ?: zone

    fun parseCatalog(jsonText: String): Map<String, Pair<Double, Double>> {
        val root = JSONObject(jsonText)
        val result = HashMap<String, Pair<Double, Double>>(root.length())
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val pair = root.optJSONArray(key) ?: continue
            if (pair.length() < 2) continue
            val lat = pair.optDouble(0, Double.NaN)
            val lon = pair.optDouble(1, Double.NaN)
            if (lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0) {
                result[key] = lat to lon
            }
        }
        return result
    }

    private fun catalog(context: Context): Map<String, Pair<Double, Double>> {
        cachedMap?.let { return it }
        return synchronized(this) {
            cachedMap ?: runCatching {
                val text = context.applicationContext.assets
                    .open("weather-cities.json")
                    .bufferedReader()
                    .use { it.readText() }
                parseCatalog(text)
            }.getOrDefault(emptyMap()).also { cachedMap = it }
        }
    }

    fun coordinates(context: Context, zone: String): Pair<Double, Double>? {
        val map = catalog(context)
        return map[zone] ?: map[normalizeZone(zone)]
    }

    fun resolveCoordinates(context: Context, place: WeatherPlace): Pair<Double, Double>? =
        if (place.latitude != null && place.longitude != null) place.latitude to place.longitude
        else coordinates(context, place.key)
}
