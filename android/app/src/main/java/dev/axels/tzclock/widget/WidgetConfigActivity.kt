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
import dev.axels.tzclock.data.WidgetOptions
import dev.axels.tzclock.data.PhotoAlbums
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.widget.Switch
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
    private lateinit var stagedStyle: WidgetStyle
    private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")
    private val valueViews = mutableMapOf<Int, TextView>()
    private lateinit var styleValue: TextView
    private var options = WidgetOptions()
    private lateinit var albumValue: TextView
    private val photoPicker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val retained = uris.take(100).mapNotNull { uri ->
                runCatching {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    uri.toString()
                }.getOrNull()
            }
            options = options.copy(photos = retained)
            albumValue.text = "${retained.size} selected photos"
        }
    }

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
        savedInstanceState?.let { state ->
            for (slot in 0..4) stagedZones[slot] = state.getString("zone$slot")
            stagedStyle = WidgetStyle.byId(state.getString("style"))
            options = WidgetOptions(state.getString("date", "weekdayDate"), state.getBoolean("showDate", true),
                state.getBoolean("weather"), state.getString("unit", "C"),
                state.getStringArrayList("photos") ?: emptyList(), state.getBoolean("rotate", true),
                state.getLong("interval", 15), state.getInt("dim", 55), state.getBoolean("blur"), state.getBoolean("24h", true))
        }
        setContentView(R.layout.activity_widget_config)
        rows = findViewById(R.id.configRows)
        buildStyle()
        for (slot in 0..4) buildZone(slot)
        buildFeatures()
        findViewById<MaterialButton>(R.id.configSave).setOnClickListener { save() }
        findViewById<MaterialButton>(R.id.configCancel).setOnClickListener { finish() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun title(text: String) = TextView(this).apply {
        this.text = text
        textSize = 12f
        setTextColor(getColor(R.color.text_muted))
        letterSpacing = 0.07f
    }

    private fun value(text: String = "") = TextView(this).apply {
        this.text = text
        textSize = 16f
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
        // Icon-only action avoids localized "Change" text wrapping on narrow screens.
        val edit = TextView(this).apply {
            text = "✎"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(getColor(R.color.text_primary))
            contentDescription = getString(R.string.config_change) + " " + label
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            setOnClickListener { onClick() }
        }
        outer.addView(edit)
        if (clear != null) {
            val remove = TextView(this).apply {
                text = "×"
                textSize = 24f
                gravity = Gravity.CENTER
                contentDescription = getString(R.string.config_remove_city)
                setTextColor(getColor(R.color.text_muted))
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(48))
                setOnClickListener { clear() }
            }
            outer.addView(remove)
        }
        rows.addView(outer)
    }

    private fun buildStyle() {
        styleValue = value(stagedStyle.label)
        row(getString(R.string.config_style_label), styleValue, {
            val labels = WidgetStyle.ALL.map { it.label }.toTypedArray()
            val selected = WidgetStyle.ALL.indexOfFirst { it.id == stagedStyle.id }
            AlertDialog.Builder(this)
                .setTitle(R.string.config_style_pick)
                .setSingleChoiceItems(labels, selected) { dialog, which ->
                    stagedStyle = WidgetStyle.ALL[which]
                    styleValue.text = stagedStyle.label
                    dialog.dismiss()
                }
                .setNegativeButton(R.string.config_cancel_short, null).show()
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
            return
        }
        val id = zone ?: ZoneId.systemDefault().id
        val now = ZonedDateTime.now(ZoneId.of(id))
        val label = if (zone == null) getString(R.string.widget_local)
                    else ZoneCatalog.shortLabel(id)
        tv.text = "$label  ·  ${now.format(clockFormat)}"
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

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        for (slot in 0..4) state.putString("zone$slot", stagedZones[slot])
        state.putString("style", stagedStyle.id)
        state.putString("date", options.dateFormat); state.putBoolean("showDate", options.showDate)
        state.putBoolean("weather", options.weather); state.putString("unit", options.unit)
        state.putStringArrayList("photos", ArrayList(options.photos)); state.putBoolean("rotate", options.rotate)
        state.putLong("interval", options.rotationMinutes); state.putInt("dim", options.dim); state.putBoolean("blur", options.blur); state.putBoolean("24h", options.use24Hour)
    }

    private fun toggle(label: String, checked: Boolean, changed: (Boolean) -> Unit) {
        rows.addView(Switch(this).apply {
            text = label; isChecked = checked; minHeight = dp(48)
            setOnCheckedChangeListener { _, enabled -> changed(enabled) }
        })
    }

    private fun choose(label: String, labels: Array<String>, initial: Int, changed: (Int) -> Unit) {
        AlertDialog.Builder(this).setTitle(label).setSingleChoiceItems(labels, initial) { dialog, index ->
            changed(index); dialog.dismiss()
        }.setNegativeButton(R.string.config_cancel_short, null).show()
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
        rows.addView(value("Weather: timezone city, not GPS. Open-Meteo.com").apply { textSize = 12f; maxLines = 3 })
        albumValue = value(if (options.photos.isEmpty()) "Default landscapes album" else "${options.photos.size} selected photos")
        row("Photo album (Photo theme)", albumValue, {
            val labels = (PhotoAlbums.bundled.map { it.first } + "Choose my photos").toTypedArray()
            choose("Photo album", labels, -1) { index ->
                if (index == PhotoAlbums.bundled.size) photoPicker.launch(arrayOf("image/*")) else {
                    options = options.copy(photos = PhotoAlbums.bundled[index].second)
                    albumValue.text = labels[index]
                }
            }
        }, {
            options = options.copy(photos = emptyList()); albumValue.text = "Default landscapes album"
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

    private fun save() {
        prefs.setOptions(widgetId, options)
        prefs.setStyle(widgetId, stagedStyle)
        for (slot in 0..4) prefs.setSlot(widgetId, slot, stagedZones[slot])
        findViewById<MaterialButton>(R.id.configSave).isEnabled = false
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { WidgetRenderer.update(applicationContext, widgetId) }
            WidgetRefreshWorker.now(applicationContext)
            setResult(RESULT_OK, android.content.Intent().putExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId
            ))
            finish()
        }
    }
}
