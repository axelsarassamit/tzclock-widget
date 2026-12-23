package dev.axels.tzclock

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import dev.axels.tzclock.data.*
import dev.axels.tzclock.databinding.ActivityMainBinding
import dev.axels.tzclock.ui.UiChrome
import dev.axels.tzclock.widget.Wide4x2Widget
import dev.axels.tzclock.widget.WidgetConfigActivity
import dev.axels.tzclock.widget.WidgetPreviewConfig
import dev.axels.tzclock.widget.WidgetRefreshWorker
import dev.axels.tzclock.widget.WidgetRenderer
import dev.axels.tzclock.widget.WidgetStyle
import kotlinx.coroutines.*
import java.time.ZoneId

/**
 * Companion launcher screen. Previews the 4x2 widget with live solar-sky phases,
 * lets the user switch themes or add a widget, and refreshes installed widgets.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    private var renderedKey: String? = null
    private val locationPermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refreshLocationWeather(true)
    }
    private var previewJob: Job? = null
    private var demoStyle = WidgetStyle.WEATHER
    private var previewSkyPhase: SkyPhase? = null
    private val themeChipButtons = mutableMapOf<WidgetStyle, MaterialButton>()
    private val skyChipButtons = mutableMapOf<SkyPhase?, MaterialButton>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        UiChrome.applyInsets(binding.root)
        binding.appVersion.text = "v${BuildConfig.VERSION_NAME}"
        buildThemeChips()
        buildSkyPhaseChips()
        binding.locationWeather.setOnClickListener {
            if (LocationWeather.granted(this)) refreshLocationWeather(true)
            else locationPermission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
        receiveAlbumShare(intent)
        binding.addWidget.setOnClickListener {
            val manager = AppWidgetManager.getInstance(this)
            val requested = runCatching {
                manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(
                    ComponentName(this, Wide4x2Widget::class.java), null, null,
                )
            }.getOrDefault(false)
            binding.statusText.text = if (requested) {
                getString(R.string.main_confirm_widget)
            } else {
                getString(R.string.main_widget_picker_fallback, getString(R.string.app_name))
            }
        }
        binding.updateCenter.setOnClickListener {
            startActivity(Intent(this, UpdateCenterActivity::class.java))
        }
        binding.updateBanner.setOnClickListener {
            startActivity(
                Intent(this, UpdateCenterActivity::class.java)
                    .putExtra(UpdateCenterActivity.EXTRA_AUTO_INSTALL, true),
            )
        }
        androidx.work.WorkManager.getInstance(this)
            .getWorkInfosForUniqueWorkLiveData("widget-refresh")
            .observe(this) { infos ->
                if (infos.any { it.state == androidx.work.WorkInfo.State.SUCCEEDED }) {
                    renderedKey = null
                    renderPreview()
                }
            }
        WidgetRefreshWorker.schedule(this)
        binding.refreshAll.setOnClickListener {
            refreshAllWidgets()
            refreshLocationWeather(true)
            binding.statusText.text = "Refreshing weather and Google Photos…"
            renderPreview()
        }
        binding.openConfigSample.setOnClickListener {
            val mgr = AppWidgetManager.getInstance(this)
            val ids = mgr.getAppWidgetIds(ComponentName(this, Wide4x2Widget::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(this, WidgetConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, ids[0])
                    putExtra(WidgetRenderer.EXTRA_KIND, WidgetRenderer.KIND_WIDE_4X2)
                }
                startActivity(intent)
                return@setOnClickListener
            }
            binding.statusText.text = getString(R.string.main_no_widget)
        }
    }

    override fun onResume() {
        super.onResume()
        routePendingAlbum()
        renderedKey = null
        checkAppUpdateAutomatically()
        refreshLocationWeather(false)
        previewJob?.cancel()
        previewJob = lifecycleScope.launch {
            while (isActive) {
                renderPreview()
                delay(30_000)
            }
        }
    }

    private fun checkAppUpdateAutomatically() {
        fun showUpdate(info: ReleaseInfo?) {
            if (info != null) {
                binding.updateBanner.text = "Update available: ${info.tag} · Tap to install"
                binding.updateBanner.visibility = View.VISIBLE
                binding.updateCenter.text = "Update Center (${info.tag} ready)"
            } else {
                binding.updateBanner.visibility = View.GONE
                binding.updateCenter.text = "Update Center"
            }
        }
        showUpdate(ReleaseUpdater.cachedAvailableUpdate(this))
        lifecycleScope.launch {
            val fresh = withContext(Dispatchers.IO) { ReleaseUpdater.checkIfDue(applicationContext) }
            showUpdate(fresh)
        }
    }

    override fun onPause() {
        previewJob?.cancel()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveAlbumShare(intent)
    }

    private fun widgetIds() = AppWidgetManager.getInstance(this)
        .getAppWidgetIds(ComponentName(this, Wide4x2Widget::class.java))

    private fun renderPreview() {
        lifecycleScope.launch {
            val id = widgetIds().firstOrNull()
            val prefs = WidgetPrefs(this@MainActivity)
            val activeStyle = id?.let { prefs.getStyle(it) } ?: demoStyle
            val activeOptions = id?.let { prefs.options(it) } ?: WidgetOptions()
            val activeZones = if (id == null) {
                listOf(null, "Europe/Stockholm", "Asia/Qatar", "Asia/Singapore", "Australia/Brisbane")
            } else {
                (0..4).map { slot -> prefs.getSlot(id, slot) }
            }
            val effectiveSkyOverride = if (activeStyle == WidgetStyle.WEATHER) previewSkyPhase else null
            val preview = if (id == null || effectiveSkyOverride != null) {
                WidgetPreviewConfig(
                    style = activeStyle,
                    options = activeOptions,
                    zones = activeZones,
                    heightDp = if (id == null) 190 else WidgetRenderer.widgetHeight(this@MainActivity, id),
                    skyPhaseOverride = effectiveSkyOverride,
                )
            } else {
                null
            }

            updateChipHighlights(activeStyle)
            binding.skyPreviewBar.visibility = if (activeStyle == WidgetStyle.WEATHER) View.VISIBLE else View.GONE

            val zone = id?.let { prefs.resolvedZoneOrNull(it, 0) } ?: ZoneId.systemDefault().id
            val place = LocationWeather.mainPlace(this@MainActivity, zone, id == null || prefs.getSlot(id, 0) == null)
            val mainWeather = WeatherRepository(this@MainActivity).cached(place.key)
            val livePhase = WidgetRenderer.resolveSkyPhase(this@MainActivity, place, mainWeather)
            val skyPrefix = when {
                effectiveSkyOverride != null -> "${effectiveSkyOverride.label} sky preview · "
                livePhase != null -> "${livePhase.label} sky · "
                else -> ""
            }
            binding.weatherSource.text = skyPrefix + (
                mainWeather?.sourceSummary() ?: "${place.label} · awaiting fresh weather"
                )

            val photoTick = if (id != null && activeStyle == WidgetStyle.PHOTO && activeOptions.rotate) {
                System.currentTimeMillis() / (FeatureRules.rotationMinutes(activeOptions.rotationMinutes) * 60_000)
            } else {
                0L
            }
            val key = listOf(photoTick, id, preview, activeStyle, activeOptions, activeZones, mainWeather, place.key, livePhase).toString()
            if (key != renderedKey) {
                val views = withContext(Dispatchers.IO) { WidgetRenderer.createViews(applicationContext, id ?: 0, preview) }
                binding.mainPreview.layoutParams = binding.mainPreview.layoutParams.apply {
                    height = ((if (id == null) 190 else WidgetRenderer.widgetHeight(this@MainActivity, id).coerceIn(110, 190)) * resources.displayMetrics.density).toInt()
                }
                binding.mainPreview.removeAllViews()
                binding.mainPreview.addView(views.apply(applicationContext, binding.mainPreview), FrameLayout.LayoutParams(-1, -1))
                renderedKey = key
            }

            if (id != null) {
                binding.statusText.text = when {
                    activeOptions.googleAlbumUrl.isNotBlank() -> SharedAlbumRepository(this@MainActivity).status(activeOptions.googleAlbumUrl)
                    effectiveSkyOverride != null -> "Previewing ${effectiveSkyOverride.label.lowercase()} sky. Your home screen widget always tracks live solar time."
                    else -> "Tap your clock to choose a theme and set up your four cities."
                }
            } else {
                binding.statusText.text = if (effectiveSkyOverride != null) {
                    "Previewing ${effectiveSkyOverride.label.lowercase()} sky. Add the widget to track live solar time automatically."
                } else {
                    "Preview a theme, then add your clock to the home screen."
                }
            }
        }
    }

    private fun buildThemeChips() {
        for (style in WidgetStyle.ALL) {
            val button = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = when (style) {
                    WidgetStyle.MIDNIGHT -> "Midnight"
                    WidgetStyle.DAYLIGHT -> "Porcelain"
                    WidgetStyle.MONO -> "Mono"
                    WidgetStyle.AURORA -> "Aurora"
                    WidgetStyle.PAPERCUT -> "Warm"
                    WidgetStyle.PHOTO -> "Photo"
                    WidgetStyle.WEATHER -> "Live"
                }
                textSize = 10f
                isAllCaps = false
                minWidth = 0
                setPadding(18, 0, 18, 0)
                layoutParams = LinearLayout.LayoutParams(-2, -1).apply { marginEnd = 8 }
                setOnClickListener {
                    val id = widgetIds().firstOrNull()
                    if (id == null) {
                        demoStyle = style
                    } else {
                        WidgetPrefs(this@MainActivity).setStyle(id, style)
                        lifecycleScope.launch(Dispatchers.IO) { WidgetRenderer.update(applicationContext, id) }
                        WidgetRefreshWorker.now(applicationContext)
                    }
                    if (style != WidgetStyle.WEATHER) previewSkyPhase = null
                    renderPreview()
                }
            }
            themeChipButtons[style] = button
            binding.themeChips.addView(button)
        }
    }

    private fun buildSkyPhaseChips() {
        val choices: List<Pair<SkyPhase?, String>> = listOf(
            null to "Live sky",
            SkyPhase.DAWN to "Dawn",
            SkyPhase.DAY to "Day",
            SkyPhase.DUSK to "Dusk",
            SkyPhase.NIGHT to "Night",
        )
        for ((phase, label) in choices) {
            val button = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = label
                textSize = 10f
                isAllCaps = false
                minWidth = 0
                minHeight = 0
                insetTop = 0
                insetBottom = 0
                setPadding(16, 0, 16, 0)
                layoutParams = LinearLayout.LayoutParams(-2, -1).apply { marginEnd = 6 }
                setOnClickListener {
                    previewSkyPhase = phase
                    renderPreview()
                }
            }
            skyChipButtons[phase] = button
            binding.skyPhaseChips.addView(button)
        }
    }

    private fun updateChipHighlights(activeStyle: WidgetStyle) {
        val accent = getColor(R.color.accent)
        val screenBg = getColor(R.color.screen_bg)
        val surface = getColor(R.color.config_surface)
        val border = getColor(R.color.config_border)
        val muted = getColor(R.color.text_muted)

        for ((style, btn) in themeChipButtons) {
            val selected = style == activeStyle
            btn.backgroundTintList = ColorStateList.valueOf(if (selected) accent else surface)
            btn.setTextColor(if (selected) screenBg else muted)
            btn.strokeColor = ColorStateList.valueOf(if (selected) accent else border)
        }
        for ((phase, btn) in skyChipButtons) {
            val selected = phase == previewSkyPhase
            btn.backgroundTintList = ColorStateList.valueOf(if (selected) accent else surface)
            btn.setTextColor(if (selected) screenBg else muted)
            btn.strokeColor = ColorStateList.valueOf(if (selected) accent else border)
        }
    }

    private fun receiveAlbumShare(intent: Intent) {
        if (intent.action != Intent.ACTION_SEND) return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val candidate = Regex("https://(?:photos\\.app\\.goo\\.gl/[^\\s]+|photos\\.google\\.com/share/[^\\s]+)").find(text)?.value ?: text
        val url = runCatching { SharedAlbumParser.validateUrl(candidate) }.getOrNull() ?: return
        intent.removeExtra(Intent.EXTRA_TEXT)
        getSharedPreferences("pending_album", MODE_PRIVATE).edit().putString("url", url).apply()
        routePendingAlbum()
    }

    private fun routePendingAlbum() {
        val pending = getSharedPreferences("pending_album", MODE_PRIVATE)
        val url = pending.getString("url", null) ?: return
        val id = widgetIds().firstOrNull() ?: return
        pending.edit().remove("url").apply()
        startActivity(
            Intent(this, WidgetConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(WidgetConfigActivity.EXTRA_GOOGLE_ALBUM_URL, url),
        )
    }

    private fun refreshLocationWeather(force: Boolean) {
        val refresh = {
            lifecycleScope.launch {
                val id = widgetIds().firstOrNull()
                val prefs = WidgetPrefs(this@MainActivity)
                val zone = id?.let { prefs.resolvedZoneOrNull(it, 0) } ?: ZoneId.systemDefault().id
                val place = LocationWeather.mainPlace(this@MainActivity, zone, id == null || prefs.getSlot(id, 0) == null)
                withContext(Dispatchers.IO) { runCatching { WeatherRepository(applicationContext).refresh(place, force) } }
                if (id != null) WidgetRefreshWorker.now(applicationContext)
                renderPreview()
            }
            Unit
        }
        if (LocationWeather.granted(this)) LocationWeather.request(this, refresh) else refresh()
    }

    private fun refreshAllWidgets() {
        WidgetRefreshWorker.now(this, forceWeather = true)
    }
}
