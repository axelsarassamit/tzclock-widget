package dev.axels.tzclock.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlin.math.round

/** Location is requested in the foreground only. No background tracking or location logging. */
object LocationWeather {
    fun granted(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun manager(context: Context) = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun coordinates(context: Context): WeatherCoordinates? = runCatching {
        if (!granted(context) || !LocationManagerCompat.isLocationEnabled(manager(context))) return null
        val prefs = context.getSharedPreferences("location_weather", Context.MODE_PRIVATE)
        if (!prefs.contains("latitude")) return null
        WeatherCoordinates(
            prefs.getString("latitude", null)!!.toDouble(),
            prefs.getString("longitude", null)!!.toDouble(),
            prefs.getLong("captured", 0),
        )
    }.getOrNull()

    fun mainPlace(context: Context, zone: String, automatic: Boolean): WeatherPlace {
        val place = WeatherPlaces.main(zone, automatic, if (automatic) coordinates(context) else null)
        return if (place.latitude == null) place.copy(label = ZoneCatalog.shortLabel(zone) + " (timezone)") else place
    }

    /**
     * Passively refreshes stored coordinates from the freshest OS-cached location
     * without waking GPS or starting background location tracking.
     */
    @SuppressLint("MissingPermission")
    fun refreshLastKnown(context: Context) {
        runCatching {
            val app = context.applicationContext
            if (!granted(app)) return
            val locationManager = manager(app)
            if (!LocationManagerCompat.isLocationEnabled(locationManager)) return
            val available = locationManager.getProviders(true)
            val fine = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val providers = (listOf("fused", LocationManager.NETWORK_PROVIDER) + if (fine) listOf(LocationManager.GPS_PROVIDER) else emptyList())
                .filter { it in available }
            val freshest = providers
                .mapNotNull { runCatching { locationManager.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time } ?: return
            val now = System.currentTimeMillis()
            if (now - freshest.time !in 0..86_400_000L) return
            val currentCaptured = app.getSharedPreferences("location_weather", Context.MODE_PRIVATE)
                .getLong("captured", 0L)
            if (freshest.time > currentCaptured) {
                store(app, freshest)
            }
        }
    }

    private fun store(context: Context, location: Location) {
        if (!location.latitude.isFinite() || !location.longitude.isFinite()) return
        context.getSharedPreferences("location_weather", Context.MODE_PRIVATE).edit()
            .putString("latitude", (round(location.latitude * 1000) / 1000).toString())
            .putString("longitude", (round(location.longitude * 1000) / 1000).toString())
            .putLong("captured", location.time)
            .apply()
    }

    @SuppressLint("MissingPermission")
    fun request(context: Context, finished: () -> Unit) {
        if (!granted(context)) {
            finished()
            return
        }
        val app = context.applicationContext
        val locationManager = manager(app)
        if (!LocationManagerCompat.isLocationEnabled(locationManager)) {
            finished()
            return
        }
        val available = runCatching { locationManager.getProviders(true) }.getOrDefault(emptyList())
        val fine = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val providers = (listOf("fused", LocationManager.NETWORK_PROVIDER) + if (fine) listOf(LocationManager.GPS_PROVIDER) else emptyList())
            .filter { it in available }
        if (providers.isEmpty()) {
            finished()
            return
        }
        val last = runCatching {
            available.mapNotNull { runCatching { locationManager.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time }
        }.getOrNull()
        if (last != null && System.currentTimeMillis() - last.time in 0..1_800_000) store(app, last)
        val handler = Handler(Looper.getMainLooper())
        val cancellations = providers.map { CancellationSignal() }
        var delivered = false
        var pending = providers.size
        lateinit var timeout: Runnable
        fun complete(location: Location?) {
            if (delivered) return
            delivered = true
            handler.removeCallbacks(timeout)
            if (location != null) store(app, location)
            cancellations.forEach { runCatching { it.cancel() } }
            finished()
        }
        timeout = Runnable { complete(null) }
        handler.postDelayed(timeout, 10_000)
        providers.forEachIndexed { index, provider ->
            runCatching {
                LocationManagerCompat.getCurrentLocation(
                    locationManager,
                    provider,
                    cancellations[index],
                    ContextCompat.getMainExecutor(app),
                ) { location ->
                    if (!delivered) {
                        pending--
                        if (location != null || pending == 0) complete(location)
                    }
                }
            }.onFailure {
                pending--
                if (pending == 0) complete(null)
            }
        }
    }
}
