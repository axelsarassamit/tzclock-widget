package dev.axels.tzclock.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.axels.tzclock.model.DateFormatStyle
import dev.axels.tzclock.model.TempUnit
import dev.axels.tzclock.model.WidgetConfig
import dev.axels.tzclock.model.WidgetTheme
import kotlinx.coroutines.flow.first

private val Context.tzClockDataStore by preferencesDataStore(name = "tzclock_widget_prefs")

class WidgetPreferencesStore(private val context: Context) {

    private fun themeKey(id: Int) = stringPreferencesKey("w_${id}_theme")
    private fun mainZoneKey(id: Int) = stringPreferencesKey("w_${id}_main_zone")
    private fun secZoneKey(id: Int, slot: Int) = stringPreferencesKey("w_${id}_sec_$slot")
    private fun use24hKey(id: Int) = booleanPreferencesKey("w_${id}_24h")
    private fun showDateKey(id: Int) = booleanPreferencesKey("w_${id}_show_date")
    private fun dateFormatKey(id: Int) = stringPreferencesKey("w_${id}_date_format")
    private fun tempUnitKey(id: Int) = stringPreferencesKey("w_${id}_temp_unit")
    private fun showWeatherKey(id: Int) = booleanPreferencesKey("w_${id}_show_weather")
    private fun photoUrisKey(id: Int) = stringPreferencesKey("w_${id}_photo_uris")
    private fun photoIndexKey(id: Int) = intPreferencesKey("w_${id}_photo_idx")
    private fun photoDimmingKey(id: Int) = intPreferencesKey("w_${id}_photo_dim")

    private val weatherTempKey = stringPreferencesKey("cached_weather_temp")
    private val weatherCondKey = stringPreferencesKey("cached_weather_cond")
    private val weatherEmojiKey = stringPreferencesKey("cached_weather_emoji")

    suspend fun getWidgetConfig(widgetId: Int): WidgetConfig {
        val prefs = context.tzClockDataStore.data.first()
        val theme = WidgetTheme.fromId(prefs[themeKey(widgetId)])
        val mainZone = prefs[mainZoneKey(widgetId)]?.takeIf { it.isNotBlank() }

        val hasAnySec = (0..3).any { prefs.contains(secZoneKey(widgetId, it)) }
        val secondaryZones = if (hasAnySec) {
            (0..3).map { slot -> prefs[secZoneKey(widgetId, slot)]?.takeIf { it.isNotBlank() } }
        } else {
            WidgetConfig.DEFAULT_SECONDARY_ZONES
        }

        val rawUris = prefs[photoUrisKey(widgetId)]
            ?.split("|")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        return WidgetConfig(
            widgetId = widgetId,
            theme = theme,
            mainZoneId = mainZone,
            secondaryZones = secondaryZones,
            use24Hour = prefs[use24hKey(widgetId)] ?: true,
            showDate = prefs[showDateKey(widgetId)] ?: true,
            dateFormat = DateFormatStyle.fromId(prefs[dateFormatKey(widgetId)]),
            tempUnit = TempUnit.fromId(prefs[tempUnitKey(widgetId)]),
            showWeather = prefs[showWeatherKey(widgetId)] ?: (theme == WidgetTheme.WEATHER),
            photoUris = rawUris,
            photoIndex = prefs[photoIndexKey(widgetId)] ?: 0,
            photoDimmingPercent = prefs[photoDimmingKey(widgetId)] ?: 45
        )
    }

    suspend fun saveWidgetConfig(config: WidgetConfig) {
        val id = config.widgetId
        context.tzClockDataStore.edit { prefs ->
            prefs[themeKey(id)] = config.theme.id
            prefs[mainZoneKey(id)] = config.mainZoneId.orEmpty()
            for (slot in 0..3) {
                prefs[secZoneKey(id, slot)] = config.secondaryZones.getOrNull(slot).orEmpty()
            }
            prefs[use24hKey(id)] = config.use24Hour
            prefs[showDateKey(id)] = config.showDate
            prefs[dateFormatKey(id)] = config.dateFormat.id
            prefs[tempUnitKey(id)] = config.tempUnit.id
            prefs[showWeatherKey(id)] = config.showWeather || config.theme == WidgetTheme.WEATHER
            prefs[photoUrisKey(id)] = config.photoUris.joinToString("|")
            prefs[photoIndexKey(id)] = config.photoIndex
            prefs[photoDimmingKey(id)] = config.photoDimmingPercent
        }
    }

    suspend fun advancePhotoIndex(widgetId: Int, fallbackCount: Int): Int {
        var next = 0
        context.tzClockDataStore.edit { prefs ->
            val current = prefs[photoIndexKey(widgetId)] ?: 0
            val urisCount = prefs[photoUrisKey(widgetId)]
                ?.split("|")
                ?.count { it.isNotBlank() }
                ?: 0
            val total = if (urisCount > 0) urisCount else fallbackCount.coerceAtLeast(1)
            next = (current + 1) % total
            prefs[photoIndexKey(widgetId)] = next
        }
        return next
    }

    suspend fun deleteWidgetConfig(widgetId: Int) {
        context.tzClockDataStore.edit { prefs ->
            prefs.remove(themeKey(widgetId))
            prefs.remove(mainZoneKey(widgetId))
            (0..3).forEach { prefs.remove(secZoneKey(widgetId, it)) }
            prefs.remove(use24hKey(widgetId))
            prefs.remove(showDateKey(widgetId))
            prefs.remove(dateFormatKey(widgetId))
            prefs.remove(tempUnitKey(widgetId))
            prefs.remove(showWeatherKey(widgetId))
            prefs.remove(photoUrisKey(widgetId))
            prefs.remove(photoIndexKey(widgetId))
            prefs.remove(photoDimmingKey(widgetId))
        }
    }

    suspend fun saveCachedWeather(zoneId: String, tempC: Int, condition: String, emoji: String) {
        context.tzClockDataStore.edit { prefs ->
            prefs[weatherTempKey] = "$zoneId|$tempC"
            prefs[weatherCondKey] = condition
            prefs[weatherEmojiKey] = emoji
        }
    }

    suspend fun getCachedWeather(zoneId: String): Triple<Int, String, String>? {
        val prefs = context.tzClockDataStore.data.first()
        val raw = prefs[weatherTempKey] ?: return null
        val parts = raw.split("|")
        if (parts.size != 2 || parts[0] != zoneId) return null
        val tempC = parts[1].toIntOrNull() ?: return null
        val cond = prefs[weatherCondKey] ?: "Clear"
        val emoji = prefs[weatherEmojiKey] ?: "☀️"
        return Triple(tempC, cond, emoji)
    }
}
