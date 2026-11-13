package dev.axels.tzclock.data

data class WidgetOptions(
    val dateFormat: String = "weekdayDate",
    val showDate: Boolean = true,
    val weather: Boolean = true,
    val unit: String = "C",
    val photos: List<String> = emptyList(),
    val rotate: Boolean = true,
    val rotationMinutes: Long = 15,
    val dim: Int = 45,
    val blur: Boolean = false,
    val use24Hour: Boolean = true,
    val googleAlbumUrl: String = "",
    val albumWifiOnly: Boolean = true,
    val mainWeatherDisplay: String = "compact",
    val mainClockFont: String = "jetbrains",
    val mainClockSize: String = "normal"
) {

    fun photo(now: Long): String? = if (photos.isEmpty()) null else photos[
        if (rotate) ((now / (FeatureRules.rotationMinutes(rotationMinutes) * 60_000)) % photos.size).toInt() else 0]
}
