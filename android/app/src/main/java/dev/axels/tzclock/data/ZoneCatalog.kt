package dev.axels.tzclock.data

import java.time.ZoneId

/**
 * Curated quick-pick zones shown at the top of the picker. The full IANA list
 * is always searchable; these are just the ones a user is most likely to want.
 */
object ZoneCatalog {

    val favorites: List<String> = listOf(
        "Asia/Bangkok",
        "Asia/Singapore",
        "Asia/Tokyo",
        "Asia/Seoul",
        "Asia/Shanghai",
        "Asia/Hong_Kong",
        "Asia/Dubai",
        "Asia/Kolkata",
        "Asia/Jakarta",
        "Asia/Manila",
        "Australia/Sydney",
        "Pacific/Auckland",
        "Europe/London",
        "Europe/Paris",
        "Europe/Berlin",
        "Europe/Moscow",
        "America/New_York",
        "America/Chicago",
        "America/Los_Angeles",
        "America/Sao_Paulo",
        "Africa/Johannesburg",
        "UTC",
    )

    val allSorted: List<String> by lazy {
        val ids = ZoneId.getAvailableZoneIds().toList()
        val favSet = favorites.toSet()
        val rest = (ids - favSet).sorted()
        favorites.filter { ids.contains(it) } + rest
    }

    fun isValid(id: String): Boolean = try {
        ZoneId.of(id); true
    } catch (_: Exception) {
        false
    }

    /** Short label like "Bangkok" / "New York" / "UTC" from "Asia/Bangkok". */
    fun shortLabel(id: String): String {
        val tail = id.substringAfterLast('/')
        return tail.replace('_', ' ')
    }

    fun offsetLabel(id: String): String {
        val zone = ZoneId.of(id)
        val offset = zone.rules.getOffset(java.time.Instant.now())
        val totalMinutes = offset.totalSeconds / 60
        val sign = if (totalMinutes >= 0) "+" else "-"
        val abs = kotlin.math.abs(totalMinutes)
        return "UTC%s%02d:%02d".format(sign, abs / 60, abs % 60)
    }
}
