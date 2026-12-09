package dev.axels.tzclock.widget

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import dev.axels.tzclock.R
import dev.axels.tzclock.data.WidgetPrefs
import android.Manifest
import androidx.activity.result.contract.ActivityResultContracts
import dev.axels.tzclock.data.LocationWeather
import dev.axels.tzclock.data.WeatherRepository
import dev.axels.tzclock.data.WeatherSettings
import dev.axels.tzclock.data.ClockAppearance
import dev.axels.tzclock.data.WidgetOptions
import dev.axels.tzclock.data.PhotoAlbums
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.Intent
import com.google.android.material.materialswitch.MaterialSwitch
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.graphics.drawable.GradientDrawable
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import dev.axels.tzclock.data.SharedAlbumParser
import dev.axels.tzclock.data.SharedAlbumRepository
import dev.axels.tzclock.ui.UiChrome
import android.widget.SeekBar
import dev.axels.tzclock.data.ZoneCatalog
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** One compact, transactional settings screen for the single 4x2 widget. */
class WidgetConfigActivity : AppCompatActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var prefs: WidgetPrefs
    private lateinit var rows: LinearLayout
    private val stagedZones = arrayOfNulls<String>(5)
    private lateinit var previewHost: FrameLayout
    private var previewJob: Job? = null
    private var stagedStyle: WidgetStyle = WidgetStyle.DEFAULT
        set(value) { field=value; refreshPreview() }
    private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")
    private val valueViews = mutableMapOf<Int, TextView>()
    private lateinit var styleValue: TextView
    private var options = WidgetOptions()
        set(value) { field=value; refreshPreview() }
    private lateinit var locationValue: TextView
    private lateinit var weatherSourceValue: TextView
    private lateinit var weatherProviderValue: TextView
    private lateinit var weatherApiKeyValue: TextView
    private var stagedWeatherProvider: String = "auto"
    private var stagedWeatherApiKey: String = ""
    private val locationPermission=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { updateLocationWeather() }
    private lateinit var albumValue: TextView
    companion object { const val EXTRA_GOOGLE_ALBUM_URL="dev.axels.tzclock.GOOGLE_ALBUM_URL" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        prefs = WidgetPrefs(this)
        prefs.setKind(widgetId, WidgetRenderer.KIND_WIDE_4X2)
        // Only seed default city slots when adding a brand new widget.
        if (!prefs.isInitialized(widgetId)) {
            val defaults = arrayOf("Europe/Stockholm", "Asia/Qatar", "Asia/Singapore", "Australia/Brisbane")
            for (i in 1..4) if (prefs.getSlot(widgetId, i) == null)
                prefs.setSlot(widgetId, i, defaults[i - 1])
            prefs.markInitialized(widgetId)
        }
        for (i in 0..4) stagedZones[i] = prefs.getSlot(widgetId, i)
        stagedStyle = prefs.getStyle(widgetId)
        options = prefs.options(widgetId)
        stagedWeatherProvider = WeatherSettings.provider(this)
        stagedWeatherApiKey = WeatherSettings.weatherApiKey(this)
        savedInstanceState?.let { state ->
            for (slot in 0..4) stagedZones[slot] = state.getString("zone$slot")
            stagedStyle = WidgetStyle.byId(state.getString("style"))
            stagedWeatherProvider = WeatherSettings.normalizeProvider(state.getString("weatherProvider"))
            stagedWeatherApiKey = state.getString("weatherApiKey", stagedWeatherApiKey)
            options = WidgetOptions(state.getString("date", "weekdayDate"), state.getBoolean("showDate", true),
                state.getBoolean("weather"), state.getString("unit", "C"),
                state.getStringArrayList("photos") ?: emptyList(), state.getBoolean("rotate", true),
                state.getLong("interval", 15), state.getInt("dim", 55), state.getBoolean("blur"), state.getBoolean("24h", true), state.getString("googleAlbum", ""), state.getBoolean("albumWifi",true), state.getString("mainWeather","compact"),state.getString("mainFont","jetbrains"),state.getString("mainSize","normal"))
        }
        if(savedInstanceState==null) intent.getStringExtra(EXTRA_GOOGLE_ALBUM_URL)?.let { shared ->
            runCatching { SharedAlbumParser.validateUrl(shared) }.getOrNull()?.let {
                options=options.copy(googleAlbumUrl=it); stagedStyle=WidgetStyle.PHOTO
            }
        }
        setContentView(R.layout.activity_widget_config)
        UiChrome.applyInsets(findViewById(android.R.id.content))
        previewHost=findViewById(R.id.configPreview)
        previewHost.layoutParams=previewHost.layoutParams.apply {height=dp(WidgetRenderer.widgetHeight(this@WidgetConfigActivity,widgetId).coerceIn(110,190))}
        rows = findViewById(R.id.configRows)
        buildStyle()
        buildAppearance()
        for (slot in 0..4) buildZone(slot)
        buildFeatures()
        refreshPreview()
        findViewById<MaterialButton>(R.id.configSave).setOnClickListener { save() }
        findViewById<MaterialButton>(R.id.configCancel).setOnClickListener { finish() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun title(text: String) = TextView(this).apply {
        this.text = text
        textSize = 10f
        setTextColor(getColor(R.color.text_muted))
        letterSpacing = 0.07f
    }

    private fun value(text: String = "") = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTextColor(getColor(R.color.text_primary))
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }

    private fun row(label: String, current: TextView, onClick: () -> Unit, clear: (() -> Unit)? = null) {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(8), dp(8))
            background = androidx.core.content.ContextCompat.getDrawable(
                this@WidgetConfigActivity, R.drawable.config_row_background
            )
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(68)
            ).apply { bottomMargin = dp(8) }
        }
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }
        info.addView(title(label))
        info.addView(current)
        outer.addView(info)
        outer.setOnClickListener { onClick() }
        val edit=ImageButton(this).apply {
            setImageResource(R.drawable.ic_edit)
            imageTintList=android.content.res.ColorStateList.valueOf(getColor(R.color.text_primary))
            setPadding(dp(12),dp(12),dp(12),dp(12))
            background=GradientDrawable().apply { setColor(0xFF1C2840.toInt());cornerRadius=dp(12).toFloat() }
            contentDescription=getString(R.string.config_change)+" "+label
            layoutParams=LinearLayout.LayoutParams(dp(44),dp(44))
            setOnClickListener { onClick() }
        }
        outer.addView(edit)
        if(clear!=null) outer.addView(ImageButton(this).apply {
            setImageResource(R.drawable.ic_close)
            imageTintList=android.content.res.ColorStateList.valueOf(getColor(R.color.text_muted))
            background=null;setPadding(dp(10),dp(10),dp(10),dp(10))
            contentDescription=getString(R.string.config_remove_city)
            layoutParams=LinearLayout.LayoutParams(dp(40),dp(44))
            setOnClickListener { clear() }
        })
        rows.addView(outer)
    }

    private fun buildStyle() {
        styleValue = value(stagedStyle.label)
        row(getString(R.string.config_style_label), styleValue, {
            val gallery=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(dp(12),0,dp(12),dp(8)) }
            val dialog=AlertDialog.Builder(this).setTitle("Visual style")
                .setView(android.widget.ScrollView(this).apply { addView(gallery) }).setNegativeButton(R.string.config_cancel_short,null).create()
            for(style in WidgetStyle.ALL) {
                val card=LinearLayout(this).apply {
                    orientation=LinearLayout.VERTICAL
                    setPadding(dp(8),dp(8),dp(8),dp(8))
                    background=GradientDrawable().apply { setColor(0xFF111A2B.toInt());cornerRadius=dp(16).toFloat();setStroke(dp(1),if(style==stagedStyle)getColor(R.color.accent) else 0xFF23314E.toInt()) }
                    layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(10) }
                }
                val thumb=FrameLayout(this).apply { layoutParams=LinearLayout.LayoutParams(-1,dp(148)) }
                card.addView(thumb)
                val preview=WidgetPreviewConfig(style,options,stagedZones.toList())
                thumb.addView(WidgetRenderer.createViews(this,widgetId,preview).apply(applicationContext,thumb))
                card.addView(value(style.label).apply { setPadding(dp(6),dp(8),0,dp(4)) })
                card.setOnClickListener { stagedStyle=style;styleValue.text=style.label;dialog.dismiss() }
                card.contentDescription="Choose "+style.label;card.isFocusable=true
                gallery.addView(card)
            }
            dialog.show()
        })
    }

    private fun buildZone(slot: Int) {
        val current = value()
        valueViews[slot] = current
        val label = if (slot == 0) getString(R.string.config_main_slot)
                    else getString(R.string.config_city_slot_fmt, slot)
        row(label, current, { pickZone(slot) },
            if (slot == 0) null else ({
                stagedZones[slot] = null
                refresh(slot)
            }))
        refresh(slot)
    }

    private fun refresh(slot: Int) {
        val zone = stagedZones[slot]
        val tv = valueViews[slot] ?: return
        if (zone == null && slot > 0) {
            tv.text = getString(R.string.config_slot_empty)
            refreshPreview()
            return
        }
        val id = zone ?: ZoneId.systemDefault().id
        val now = ZonedDateTime.now(ZoneId.of(id))
        val label = if (zone == null) getString(R.string.widget_local)
                    else ZoneCatalog.shortLabel(id)
        tv.text = "$label  ·  ${now.format(clockFormat)}"
        refreshPreview()
    }

    private fun pickZone(slot: Int) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val search = EditText(this).apply {
            hint = getString(R.string.config_search_hint)
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
        }
        val list = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(360))
        }
        val ids = ZoneCatalog.allSorted
        val results = mutableListOf<String>()
        val adapter = ArrayAdapter<String>(this, android.R.layout.simple_list_item_1)
        list.adapter = adapter
        fun filter(query: String) {
            val q = query.trim().lowercase()
            results.clear()
            results.addAll(ids.filter {
                q.isEmpty() || it.lowercase().contains(q) ||
                    ZoneCatalog.shortLabel(it).lowercase().contains(q)
            })
            adapter.setNotifyOnChange(false)
            adapter.clear()
            adapter.addAll(results)
            adapter.notifyDataSetChanged()
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = filter(s?.toString().orEmpty())
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        filter("")
        container.addView(search)
        container.addView(list)
        val builder = AlertDialog.Builder(this)
            .setTitle(if (slot == 0) R.string.config_pick_main else R.string.config_pick_secondary)
            .setView(container)
            .setNegativeButton(R.string.config_cancel_short, null)
        if (slot == 0) builder.setNeutralButton(R.string.config_use_phone_time) { _, _ ->
            stagedZones[0] = null
            refresh(0)
        }
        val dialog = builder.create()
        list.setOnItemClickListener { _, _, position, _ ->
            stagedZones[slot] = results[position]
            refresh(slot)
            dialog.dismiss()
        }
        dialog.show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        for (slot in 0..4) outState.putString("zone$slot", stagedZones[slot])
        outState.putString("style", stagedStyle.id)
        outState.putString("date", options.dateFormat); outState.putBoolean("showDate", options.showDate)
        outState.putBoolean("weather", options.weather); outState.putString("unit", options.unit)
        outState.putStringArrayList("photos", ArrayList(options.photos)); outState.putBoolean("rotate", options.rotate)
        outState.putLong("interval", options.rotationMinutes); outState.putInt("dim", options.dim); outState.putBoolean("blur", options.blur); outState.putBoolean("24h", options.use24Hour)
        outState.putString("googleAlbum",options.googleAlbumUrl);outState.putBoolean("albumWifi",options.albumWifiOnly)
        outState.putString("mainWeather",options.mainWeatherDisplay);outState.putString("mainFont",options.mainClockFont);outState.putString("mainSize",options.mainClockSize)
        outState.putString("weatherProvider", stagedWeatherProvider)
        outState.putString("weatherApiKey", stagedWeatherApiKey)
    }

    private fun toggle(label: String, checked: Boolean, changed: (Boolean) -> Unit) {
        rows.addView(MaterialSwitch(this).apply {
            text = label; isChecked = checked; minHeight = dp(56);textSize=12f
            setPadding(dp(16),dp(8),dp(16),dp(8))
            background=androidx.core.content.ContextCompat.getDrawable(this@WidgetConfigActivity,R.drawable.config_row_background)
            layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) }
            setOnCheckedChangeListener { _, enabled -> changed(enabled) }
        })
    }

    private fun choose(label: String, labels: Array<String>, initial: Int, changed: (Int) -> Unit) {
        AlertDialog.Builder(this).setTitle(label).setSingleChoiceItems(labels, initial) { dialog, index ->
            changed(index); dialog.dismiss()
        }.setNegativeButton(R.string.config_cancel_short, null).show()
    }

    private fun buildAppearance() {
        val fontLabels=arrayOf("Monospace","Light sans","Sans medium","Serif")
        val fontValue=value(fontLabels[ClockAppearance.fonts.indexOf(ClockAppearance.font(options.mainClockFont))])
        row("Main time font",fontValue,{
            choose("Main time font",fontLabels,ClockAppearance.fonts.indexOf(ClockAppearance.font(options.mainClockFont))) { index ->
                options=options.copy(mainClockFont=ClockAppearance.fonts[index]);fontValue.text=fontLabels[index]
            }
        })
        val sizeLabels=arrayOf("Small","Default","Large","Extra large")
        val sizeValue=value(sizeLabels[ClockAppearance.sizes.indexOf(ClockAppearance.size(options.mainClockSize))])
        row("Main time size",sizeValue,{
            choose("Main time size",sizeLabels,ClockAppearance.sizes.indexOf(ClockAppearance.size(options.mainClockSize))) { index ->
                options=options.copy(mainClockSize=ClockAppearance.sizes[index]);sizeValue.text=sizeLabels[index]
            }
        })
        rows.addView(value("Time automatically shrinks to fit your widget.").apply {textSize=11f;maxLines=2})
        val weatherLabels=arrayOf("Icon and temperature","Icon, temperature and condition","Temperature only","Hidden")
        val weatherValue=value(weatherLabels[ClockAppearance.weatherModes.indexOf(ClockAppearance.weather(options.mainWeatherDisplay))])
        row("Main weather display",weatherValue,{
            choose("Main weather display",weatherLabels,ClockAppearance.weatherModes.indexOf(ClockAppearance.weather(options.mainWeatherDisplay))) { index ->
                options=options.copy(mainWeatherDisplay=ClockAppearance.weatherModes[index]);weatherValue.text=weatherLabels[index]
            }
        })
    }

    private fun buildFeatures() {
        val formats = arrayOf("weekdayDate", "dayDateYear", "short", "weekdayOnly")
        val labels = arrayOf("Weekday and date", "Day, date and year", "Short date", "Weekday only")
        val date = value(labels[formats.indexOf(options.dateFormat).coerceAtLeast(0)])
        row("Date format", date, {
            choose("Date format", labels, formats.indexOf(options.dateFormat)) { index ->
                options = options.copy(dateFormat = formats[index]); date.text = labels[index]
            }
        })
        toggle("Use 24-hour time", options.use24Hour) { options = options.copy(use24Hour = it) }
        toggle("Show date (off shows weekday)", options.showDate) { options = options.copy(showDate = it) }
        toggle("Show city weather and temperature", options.weather) { options = options.copy(weather = it) }
        toggle("Use Fahrenheit", options.unit == "F") { options = options.copy(unit = if (it) "F" else "C") }
        weatherSourceValue=value("Weather source: checking cached data").apply {textSize=11f;maxLines=4;ellipsize=null;setPadding(0,dp(4),0,dp(12))}
        rows.addView(weatherSourceValue)
        weatherProviderValue = value(WeatherSettings.labelFor(stagedWeatherProvider))
        row("Weather provider", weatherProviderValue, {
            val currentIdx = WeatherSettings.providerIds.indexOf(stagedWeatherProvider).coerceAtLeast(0)
            choose("Weather provider", WeatherSettings.providerLabels, currentIdx) { index ->
                stagedWeatherProvider = WeatherSettings.providerIds[index]
                weatherProviderValue.text = WeatherSettings.providerLabels[index]
            }
        })
        weatherApiKeyValue = value(weatherApiKeySummary())
        row("WeatherAPI.com key (optional)", weatherApiKeyValue, { editWeatherApiKey() }, {
            stagedWeatherApiKey = ""
            if (stagedWeatherProvider == "weatherapi") {
                stagedWeatherProvider = "auto"
                weatherProviderValue.text = WeatherSettings.labelFor(stagedWeatherProvider)
            }
            weatherApiKeyValue.text = weatherApiKeySummary()
        })
        locationValue=value(if(LocationWeather.granted(this)) "Update phone location" else "Enable phone location")
        row("Automatic/local weather",locationValue,{
            if(LocationWeather.granted(this)) updateLocationWeather()
            else locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
        })
        rows.addView(value("Auto (Hyper-local) queries your exact phone GPS via Open-Meteo best_match / MET Norway (Yr.no), preferring nearby NOAA stations within 10 km, or WeatherAPI.com if an optional key is provided.").apply {textSize=11f;maxLines=5})
        albumValue=value(albumSummary())
        row("Google Photos shared album",albumValue,{ editGoogleAlbum() },{
            options=options.copy(googleAlbumUrl="");albumValue.text=albumSummary()
        })
        rows.addView(value("Album additions and removals are checked about every 15 minutes. Android may delay refreshes.").apply { textSize=11f;maxLines=3;setPadding(0,0,0,dp(12)) })
        toggle("Sync Google Photos on Wi-Fi only",options.albumWifiOnly) { options=options.copy(albumWifiOnly=it) }
        val builtin=value("Optional bundled artwork")
        row("Built-in backgrounds",builtin,{
            val labels=PhotoAlbums.bundled.map { it.first }.toTypedArray()
            choose("Built-in backgrounds",labels,-1) { index ->
                options=options.copy(googleAlbumUrl="",photos=PhotoAlbums.bundled[index].second)
                albumValue.text=albumSummary();builtin.text=labels[index]
            }
        })
        toggle("Rotate album photos", options.rotate) { options = options.copy(rotate = it) }
        val intervals = longArrayOf(15, 30, 60, 360, 1440)
        val intervalLabels = arrayOf("15 minutes", "30 minutes", "1 hour", "6 hours", "1 day")
        val interval = value(intervalLabels[intervals.indexOf(options.rotationMinutes).coerceAtLeast(0)])
        row("Rotation interval (Android may delay)", interval, {
            choose("Rotation interval", intervalLabels, intervals.indexOf(options.rotationMinutes)) { index ->
                options = options.copy(rotationMinutes = intervals[index]); interval.text = intervalLabels[index]
            }
        })
        toggle("Blur photo background", options.blur) { options = options.copy(blur = it) }
        val dimLabel = value("Photo dimming: ${options.dim}%")
        rows.addView(dimLabel)
        rows.addView(SeekBar(this).apply {
            max = 75; progress = options.dim - 10
            contentDescription = "Photo dimming"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                    options = options.copy(dim = progress + 10); dimLabel.text = "Photo dimming: ${options.dim}%"
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        })
    }

    private fun weatherApiKeySummary(): String =
        if (stagedWeatherApiKey.isBlank()) "Optional · 100k free calls/mo at weatherapi.com"
        else "Configured (••••${stagedWeatherApiKey.takeLast(4)})"

    private fun editWeatherApiKey() {
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val input = EditText(this).apply {
            hint = "Paste WeatherAPI.com key"
            setText(stagedWeatherApiKey)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine(true)
        }
        form.addView(input)
        form.addView(
            value("Free personal keys at weatherapi.com blend nearby stations and radar at your exact GPS coordinates.").apply {
                textSize = 12f
                maxLines = 4
                setPadding(0, dp(12), 0, dp(8))
            },
        )
        AlertDialog.Builder(this)
            .setTitle("WeatherAPI.com API key")
            .setView(form)
            .setPositiveButton("Save key") { _, _ ->
                stagedWeatherApiKey = input.text.toString().trim()
                if (stagedWeatherApiKey.isNotEmpty() && stagedWeatherProvider == "auto") {
                    stagedWeatherProvider = "weatherapi"
                    weatherProviderValue.text = WeatherSettings.labelFor(stagedWeatherProvider)
                }
                weatherApiKeyValue.text = weatherApiKeySummary()
            }
            .setNegativeButton(R.string.config_cancel_short, null)
            .show()
    }

    private fun albumSummary(): String {
        if(options.googleAlbumUrl.isBlank()) return "Connect your Google Photos album"
        val repo=SharedAlbumRepository(this)
        return repo.snapshot(options.googleAlbumUrl)?.let { "${it.title} · ${it.photos.size} photos" } ?: "Shared album ready to sync"
    }

    private fun editGoogleAlbum() {
        val form=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),0) }
        val input=EditText(this).apply { hint="https://photos.app.goo.gl/…";setText(options.googleAlbumUrl);inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI;maxLines=3 }
        form.addView(input)
        form.addView(value("Use a shared Google Photos album. Anyone with its link can view it. New photos are picked up on refresh.").apply { textSize=12f;maxLines=5;setPadding(0,dp(12),0,dp(8)) })
        if(options.googleAlbumUrl.isNotBlank()) form.addView(value(SharedAlbumRepository(this).status(options.googleAlbumUrl)).apply {textSize=11f;maxLines=3})
        val dialog=AlertDialog.Builder(this).setTitle("Google Photos album").setView(form)
            .setPositiveButton("Use album",null).setNegativeButton(R.string.config_cancel_short,null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                runCatching { SharedAlbumParser.validateUrl(input.text.toString()) }.fold({ url ->
                    options=options.copy(googleAlbumUrl=url,photos=emptyList());stagedStyle=WidgetStyle.PHOTO
                    styleValue.text=stagedStyle.label;albumValue.text=albumSummary();dialog.dismiss()
                },{ input.error="Enter a valid Google Photos shared-album link." })
            }
        }
        dialog.show()
    }

    private fun refreshPreview() {
        if(!::previewHost.isInitialized || !::prefs.isInitialized) return
        previewJob?.cancel()
        previewJob=lifecycleScope.launch {
            delay(100)
            val preview=WidgetPreviewConfig(stagedStyle,options,stagedZones.toList(),WidgetRenderer.widgetHeight(this@WidgetConfigActivity,widgetId))
            val views=withContext(Dispatchers.IO) { WidgetRenderer.createViews(applicationContext,widgetId,preview) }
            if(::weatherSourceValue.isInitialized) {
                val zone=stagedZones[0] ?: ZoneId.systemDefault().id
                val place=LocationWeather.mainPlace(this@WidgetConfigActivity,zone,stagedZones[0]==null)
                val cached=WeatherRepository(applicationContext).cached(place.key)
                val phase=WidgetRenderer.resolveSkyPhase(this@WidgetConfigActivity,place,cached)
                val sky=phase?.let { "${it.label} sky · " }.orEmpty()
                weatherSourceValue.text=sky+(cached?.sourceSummary() ?: "Weather source: waiting for current data")
            }
            previewHost.removeAllViews()
            previewHost.addView(views.apply(applicationContext,previewHost),FrameLayout.LayoutParams(-1,-1))
        }
    }

    private fun updateLocationWeather() {
        if(!::locationValue.isInitialized) return
        locationValue.text="Updating location…"
        LocationWeather.request(this) {
            lifecycleScope.launch {
                val place=LocationWeather.mainPlace(this@WidgetConfigActivity,stagedZones[0] ?: ZoneId.systemDefault().id,stagedZones[0]==null)
                withContext(Dispatchers.IO) {runCatching {WeatherRepository(applicationContext).refresh(place,true)}}
                locationValue.text=place.label
                WidgetRefreshWorker.now(applicationContext);refreshPreview()
            }
        }
    }

    private fun save() {
        prefs.setOptions(widgetId, options)
        prefs.setStyle(widgetId, stagedStyle)
        for (slot in 0..4) prefs.setSlot(widgetId, slot, stagedZones[slot])
        WeatherSettings.setProvider(this, stagedWeatherProvider)
        WeatherSettings.setWeatherApiKey(this, stagedWeatherApiKey)
        findViewById<MaterialButton>(R.id.configSave).isEnabled = false
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { WidgetRenderer.update(applicationContext, widgetId) }
            WidgetRefreshWorker.now(applicationContext, forceWeather = true)
            setResult(RESULT_OK, android.content.Intent().putExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId
            ))
            finish()
        }
    }
}
