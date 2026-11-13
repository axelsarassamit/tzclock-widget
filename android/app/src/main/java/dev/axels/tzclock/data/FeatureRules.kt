package dev.axels.tzclock.data

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object FeatureRules {

    fun newer(candidate: String, current: String): Boolean {
        fun parse(s: String): List<Int>? = s.removePrefix("v").takeIf { it.matches(Regex("[0-9]+\\.[0-9]+\\.[0-9]+")) }
            ?.split(".")?.map { it.toIntOrNull() ?: return null }
        val a = parse(candidate) ?: return false
        val b = parse(current) ?: return false
        for (i in 0..2) if (a[i] != b[i]) return a[i] > b[i]
        return false
    }

    fun dayOffset(now: Instant, city: ZoneId, main: ZoneId): Long =
        ChronoUnit.DAYS.between(now.atZone(main).toLocalDate(), now.atZone(city).toLocalDate())

    fun rotationMinutes(value: Long) = value.coerceIn(15, 1440)

    fun datePattern(format: String, show: Boolean) = if (!show) "EEEE" else when (format) {
        "dayDateYear" -> "EEEE · d MMM yyyy"
        "short" -> "EEE · d MMM"
        "weekdayOnly" -> "EEEE"
        else -> "EEEE · d MMM"
    }

    fun condition(code: Int, day: Boolean): String = when (code) {
        0 -> if (day) "Sunny" else "Clear night"
        1, 2 -> "Partly cloudy"
        3 -> "Cloudy"
        45, 48 -> "Fog"
        in 51..67, in 80..82 -> "Rain"
        in 71..77, 85, 86 -> "Snow"
        95, 96, 99 -> "Thunderstorm"
        else -> "Unavailable"
    }
}
