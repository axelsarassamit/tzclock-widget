package dev.axels.tzclock.data

import android.content.Context

/** App-wide hyper-local weather provider and optional WeatherAPI.com key settings. */
object WeatherSettings {
    private const val FILE = "weather_settings"
    private const val KEY_PROVIDER = "provider"
    private const val KEY_WEATHERAPI_KEY = "weatherapi_key"

    val providerIds = listOf("auto", "open-meteo", "met-no", "noaa", "weatherapi")
    val providerLabels = arrayOf(
        "Auto (Hyper-local)",
        "Open-Meteo (Exact GPS)",
        "MET Norway / Yr.no",
        "NOAA Airport Station",
        "WeatherAPI.com (API key)",
    )

    fun normalizeProvider(value: String?): String =
        value?.takeIf { it in providerIds } ?: "auto"

    fun labelFor(providerId: String): String {
        val index = providerIds.indexOf(normalizeProvider(providerId)).coerceAtLeast(0)
        return providerLabels[index]
    }

    fun provider(context: Context): String = normalizeProvider(
        context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_PROVIDER, "auto"),
    )

    fun setProvider(context: Context, provider: String) {
        context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROVIDER, normalizeProvider(provider))
            .apply()
    }

    fun weatherApiKey(context: Context): String =
        context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_WEATHERAPI_KEY, "")
            .orEmpty()
            .trim()

    fun setWeatherApiKey(context: Context, apiKey: String) {
        context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WEATHERAPI_KEY, apiKey.trim())
            .apply()
    }
}
