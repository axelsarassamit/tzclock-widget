package dev.axels.tzclock.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dev.axels.tzclock.widget.WidgetRenderer
import dev.axels.tzclock.widget.WidgetStyle
import java.time.ZoneId

/**
 * Preferences for each installed widget instance, keyed by appWidgetId.
 * Slot 0 is always "Local" (phone's current timezone). Slots 1..N are
 * user-picked IANA IDs. A slot with null means "hide this row".
 */
class WidgetPrefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun getKind(appWidgetId: Int): String =
        sp.getString(key(appWidgetId, "kind"), WidgetRenderer.KIND_WIDE_4X2)
            ?: WidgetRenderer.KIND_WIDE_4X2

    fun setKind(appWidgetId: Int, kind: String) =
        sp.edit { putString(key(appWidgetId, "kind"), kind) }

    fun getStyle(appWidgetId: Int): WidgetStyle =
        WidgetStyle.byId(sp.getString(key(appWidgetId, "style"), null))

    fun setStyle(appWidgetId: Int, style: WidgetStyle) =
        sp.edit { putString(key(appWidgetId, "style"), style.id) }

    fun setSlot(appWidgetId: Int, slot: Int, zoneId: String?) =
        sp.edit {
            if (zoneId == null) remove(key(appWidgetId, "slot_$slot"))
            else putString(key(appWidgetId, "slot_$slot"), zoneId)
        }

    fun getSlot(appWidgetId: Int, slot: Int): String? =
        sp.getString(key(appWidgetId, "slot_$slot"), null)
    /**
     * Resolve the effective zone string for slot 0. Slot 0 defaults to the
     * phone's current zone, but the user can pin a different one here if they
     * want a stable "main" clock that survives travel.
     */

    fun resolvedZoneOrNull(appWidgetId: Int, slot: Int): String? {
        if (slot == 0) {
            val pinned = getSlot(appWidgetId, 0)
            return pinned ?: ZoneId.systemDefault().id
        }
        return getSlot(appWidgetId, slot)
    }
    /** Prevent clearing all secondary slots from resetting defaults on reopen. */

    fun isInitialized(appWidgetId: Int): Boolean =
        sp.getBoolean(key(appWidgetId, "initialized"), false)

    fun markInitialized(appWidgetId: Int) =
        sp.edit { putBoolean(key(appWidgetId, "initialized"), true) }

    fun clear(appWidgetId: Int) = sp.edit {
        val prefix = "wid_${appWidgetId}_"
        sp.all.keys.filter { it.startsWith(prefix) }.forEach { remove(it) }
    }

    fun options(id: Int): WidgetOptions = WidgetOptions(
        sp.getString(key(id, "date_format"), "weekdayDate") ?: "weekdayDate",
        sp.getBoolean(key(id, "show_date"), true),
        sp.getBoolean(key(id, "weather"), true),
        sp.getString(key(id, "unit"), "C") ?: "C",
        sp.getString(key(id, "photos"), "")?.split("\n")?.filter { it.isNotBlank() } ?: emptyList(),
        sp.getBoolean(key(id, "rotate"), true),
        sp.getLong(key(id, "rotation_minutes"), 15),
        sp.getInt(key(id, "dim"), 45),
        sp.getBoolean(key(id, "blur"), false),
        sp.getBoolean(key(id, "24_hour"), true),
        sp.getString(key(id, "google_album_url"), "") ?: "",
        sp.getBoolean(key(id, "album_wifi_only"), true),
        ClockAppearance.weather(sp.getString(key(id,"main_weather_display"),"compact") ?: "compact"),
        ClockAppearance.font(sp.getString(key(id,"main_clock_font"),"jetbrains") ?: "jetbrains"),
        ClockAppearance.size(sp.getString(key(id,"main_clock_size"),"normal") ?: "normal")
    )

    fun setOptions(id: Int, options: WidgetOptions) = sp.edit {
        putString(key(id, "date_format"), options.dateFormat)
        putBoolean(key(id, "show_date"), options.showDate)
        putBoolean(key(id, "weather"), options.weather)
        putString(key(id, "unit"), options.unit)
        putString(key(id, "photos"), options.photos.joinToString("\n"))
        putBoolean(key(id, "rotate"), options.rotate)
        putLong(key(id, "rotation_minutes"), FeatureRules.rotationMinutes(options.rotationMinutes))
        putInt(key(id, "dim"), options.dim.coerceIn(10,85))
        putBoolean(key(id, "blur"), options.blur)
        putBoolean(key(id, "24_hour"), options.use24Hour)
        putString(key(id, "google_album_url"), options.googleAlbumUrl)
        putBoolean(key(id, "album_wifi_only"), options.albumWifiOnly)
        putString(key(id,"main_weather_display"),ClockAppearance.weather(options.mainWeatherDisplay))
        putString(key(id,"main_clock_font"),ClockAppearance.font(options.mainClockFont))
        putString(key(id,"main_clock_size"),ClockAppearance.size(options.mainClockSize))
    }

    private fun key(appWidgetId: Int, name: String) = "wid_${appWidgetId}_$name"

    companion object {
        private const val FILE = "tzclock_widgets"
    }
}
