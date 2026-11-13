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
        setContentView(R.layout.activity_widget_config)
        rows = findViewById(R.id.configRows)
        buildStyle()
        for (slot in 0..4) buildZone(slot)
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

    private fun save() {
        prefs.setStyle(widgetId, stagedStyle)
        for (slot in 0..4) prefs.setSlot(widgetId, slot, stagedZones[slot])
        WidgetRenderer.update(this, widgetId, WidgetRenderer.KIND_WIDE_4X2)
        setResult(RESULT_OK, android.content.Intent().putExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId
        ))
        finish()
    }
}
