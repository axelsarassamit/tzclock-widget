package dev.axels.tzclock.model

import android.graphics.Color
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class WidgetTheme(
    val id: String,
    val label: String,
    val bgStartColor: Int,
    val bgEndColor: Int,
    val borderColor: Int,
    val accentColor: Int,
    val textPrimaryColor: Int,
    val textMutedColor: Int,
    val dividerColor: Int,
    val cornerRadiusDp: Float,
    val isDark: Boolean
) {
    MIDNIGHT(
        id = "midnight",
        label = "Midnight Glass",
        bgStartColor = Color.parseColor("#18223C"),
        bgEndColor = Color.parseColor("#101827"),
        borderColor = Color.parseColor("#293656"),
        accentColor = Color.parseColor("#69E5D1"),
        textPrimaryColor = Color.parseColor("#F6F8FF"),
        textMutedColor = Color.parseColor("#A8B4CA"),
        dividerColor = Color.parseColor("#293656"),
        cornerRadiusDp = 22f,
        isDark = true
    ),
    DAYLIGHT(
        id = "daylight",
        label = "Porcelain Daylight",
        bgStartColor = Color.parseColor("#F6F5F1"),
        bgEndColor = Color.parseColor("#ECEAE4"),
        borderColor = Color.parseColor("#D7DDE0"),
        accentColor = Color.parseColor("#087E83"),
        textPrimaryColor = Color.parseColor("#17212D"),
        textMutedColor = Color.parseColor("#60717E"),
        dividerColor = Color.parseColor("#D7DDE0"),
        cornerRadiusDp = 22f,
        isDark = false
    ),
    MONO(
        id = "mono",
        label = "Mono Graphite",
        bgStartColor = Color.parseColor("#17191D"),
        bgEndColor = Color.parseColor("#17191D"),
        borderColor = Color.parseColor("#343A42"),
        accentColor = Color.parseColor("#F5F5F4"),
        textPrimaryColor = Color.parseColor("#F5F5F4"),
        textMutedColor = Color.parseColor("#A7ADB5"),
        dividerColor = Color.parseColor("#343A42"),
        cornerRadiusDp = 14f,
        isDark = true
    ),
    AURORA(
        id = "aurora",
        label = "Aurora Night",
        bgStartColor = Color.parseColor("#172449"),
        bgEndColor = Color.parseColor("#0C1226"),
        borderColor = Color.parseColor("#414E78"),
        accentColor = Color.parseColor("#8CEBFF"),
        textPrimaryColor = Color.parseColor("#EFF5FF"),
        textMutedColor = Color.parseColor("#B6A7FF"),
        dividerColor = Color.parseColor("#414E78"),
        cornerRadiusDp = 22f,
        isDark = true
    ),
    PAPERCUT(
        id = "papercut",
        label = "Warm Paper",
        bgStartColor = Color.parseColor("#F3ECDC"),
        bgEndColor = Color.parseColor("#F3ECDC"),
        borderColor = Color.parseColor("#D6C7B3"),
        accentColor = Color.parseColor("#9D4E45"),
        textPrimaryColor = Color.parseColor("#2A2927"),
        textMutedColor = Color.parseColor("#776F67"),
        dividerColor = Color.parseColor("#D6C7B3"),
        cornerRadiusDp = 22f,
        isDark = false
    ),
    PHOTO(
        id = "photo",
        label = "Rotating Photo Album",
        bgStartColor = Color.parseColor("#0B1220"),
        bgEndColor = Color.parseColor("#0B1220"),
        borderColor = Color.parseColor("#40FFFFFF"),
        accentColor = Color.parseColor("#6FE7D1"),
        textPrimaryColor = Color.WHITE,
        textMutedColor = Color.parseColor("#E6FFFFFF"),
        dividerColor = Color.parseColor("#38FFFFFF"),
        cornerRadiusDp = 22f,
        isDark = true
    ),
    WEATHER(
        id = "weather",
        label = "Live Weather Theme",
        bgStartColor = Color.parseColor("#121F38"),
        bgEndColor = Color.parseColor("#0A1324"),
        borderColor = Color.parseColor("#556FE7D1"),
        accentColor = Color.parseColor("#FFD166"),
        textPrimaryColor = Color.WHITE,
        textMutedColor = Color.parseColor("#A2C2E8"),
        dividerColor = Color.parseColor("#40A2C2E8"),
        cornerRadiusDp = 22f,
        isDark = true
    );

    companion object {
        fun fromId(id: String?): WidgetTheme = entries.find { it.id == id } ?: MIDNIGHT
    }
}

enum class DateFormatStyle(val id: String, val label: String) {
    WEEKDAY_DATE("weekdayDate", "Weekday & Date"),
    FULL_DATE_YEAR("dayDateYear", "Full Date with Year"),
    COMPACT("short", "Compact Date"),
    WEEKDAY_ONLY("weekdayOnly", "Weekday Only");

    companion object {
        fun fromId(id: String?): DateFormatStyle = entries.find { it.id == id } ?: WEEKDAY_DATE
    }
}

enum class TempUnit(val id: String) {
    CELSIUS("C"),
    FAHRENHEIT("F");

    companion object {
        fun fromId(id: String?): TempUnit = if (id == "F") FAHRENHEIT else CELSIUS
    }
}

data class CityWeather(
    val tempC: Int,
    val conditionLabel: String,
    val iconEmoji: String,
    val bgStartColor: Int,
    val bgEndColor: Int
) {
    fun formattedTemp(unit: TempUnit): String {
        val value = if (unit == TempUnit.FAHRENHEIT) ((tempC * 9) / 5 + 32) else tempC
        return "${value}°${unit.id}"
    }
}

data class WidgetConfig(
    val widgetId: Int,
    val theme: WidgetTheme = WidgetTheme.MIDNIGHT,
    val mainZoneId: String? = null,
    val secondaryZones: List<String?> = DEFAULT_SECONDARY_ZONES,
    val use24Hour: Boolean = true,
    val showDate: Boolean = true,
    val dateFormat: DateFormatStyle = DateFormatStyle.WEEKDAY_DATE,
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val showWeather: Boolean = false,
    val photoUris: List<String> = emptyList(),
    val photoIndex: Int = 0,
    val photoDimmingPercent: Int = 45
) {
    companion object {
        val DEFAULT_SECONDARY_ZONES: List<String?> = listOf(
            "Europe/Stockholm",
            "Asia/Qatar",
            "Asia/Singapore",
            "Australia/Brisbane"
        )
    }
}

object ZoneFormatter {
    val FAVORITE_ZONES: List<String> = listOf(
        "Europe/Stockholm",
        "Asia/Qatar",
        "Asia/Singapore",
        "Australia/Brisbane",
        "Asia/Bangkok",
        "Asia/Tokyo",
        "Asia/Seoul",
        "Asia/Shanghai",
        "Asia/Hong_Kong",
        "Asia/Dubai",
        "Asia/Kolkata",
        "Australia/Sydney",
        "Pacific/Auckland",
        "Europe/London",
        "Europe/Paris",
        "Europe/Berlin",
        "America/New_York",
        "America/Chicago",
        "America/Los_Angeles",
        "America/Sao_Paulo",
        "UTC"
    )

    fun shortCityLabel(zoneId: String?): String {
        if (zoneId.isNullOrBlank()) return "LOCAL"
        if (zoneId == "UTC") return "UTC"
        return zoneId.substringAfterLast('/').replace('_', ' ').uppercase(Locale.US)
    }

    fun formatDateHeader(zoneId: String?, style: DateFormatStyle, showDate: Boolean, now: Instant = Instant.now()): String {
        val zone = if (zoneId.isNullOrBlank()) ZoneId.systemDefault() else ZoneId.of(zoneId)
        val zoned = now.atZone(zone)
        if (!showDate || style == DateFormatStyle.WEEKDAY_ONLY) {
            return zoned.format(DateTimeFormatter.ofPattern("EEEE", Locale.US)).uppercase(Locale.US)
        }
        return when (style) {
            DateFormatStyle.WEEKDAY_DATE ->
                zoned.format(DateTimeFormatter.ofPattern("EEEE · d MMM", Locale.US)).uppercase(Locale.US)
            DateFormatStyle.FULL_DATE_YEAR ->
                zoned.format(DateTimeFormatter.ofPattern("EEEE · d MMM yyyy", Locale.US)).uppercase(Locale.US)
            DateFormatStyle.COMPACT ->
                zoned.format(DateTimeFormatter.ofPattern("EEE · d MMM", Locale.US)).uppercase(Locale.US)
            DateFormatStyle.WEEKDAY_ONLY ->
                zoned.format(DateTimeFormatter.ofPattern("EEEE", Locale.US)).uppercase(Locale.US)
        }
    }
}
