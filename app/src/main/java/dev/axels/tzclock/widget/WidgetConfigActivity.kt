package dev.axels.tzclock.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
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

/**
 * Configures which timezones appear on a widget instance. Slot 0 = main,
 * slots 1..maxSecondaries are secondary rows. Layout selection is done by
 * choosing a widget size in the launcher, not here.
 */
class WidgetConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var kind: String
    private lateinit var prefs: WidgetPrefs
    private lateinit var rows: LinearLayout
    private val valueViews = HashMap<Int, TextView>()
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm '·' EEE")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.activity_widget_config)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish(); return
        }

        kind = intent.getStringExtra(WidgetRenderer.EXTRA_KIND)
            ?: WidgetRenderer.kindForProvider(lookupProvider())
            ?: WidgetRenderer.KIND_WIDE_4X2

        prefs = WidgetPrefs(this)
        prefs.setKind(appWidgetId, kind)

        seedDefaultsIfNew()

        rows = findViewById(R.id.configRows)
        findViewById<TextView>(R.id.configTitle).text = getString(
            R.string.config_title_fmt,
            getString(
                when (kind) {
                    WidgetRenderer.KIND_WIDE_4X1 -> R.string.widget_wide_4x1_label
                    WidgetRenderer.KIND_TALL_2X4 -> R.string.widget_tall_2x4_label
                    else -> R.string.widget_wide_4x2_label
                }
            )
        )

        buildStyleRow()
        buildRow(0, primary = true)
        for (slot in 1..WidgetRenderer.maxSecondaries(kind)) buildRow(slot, primary = false)

        findViewById<MaterialButton>(R.id.configSave).setOnClickListener { onSave() }
        findViewById<MaterialButton>(R.id.configCancel).setOnClickListener { finish() }
    }

    private lateinit var styleValueTv: TextView

    private fun buildStyleRow() {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }
        val labelCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val nameTv = TextView(this).apply {
            text = getString(R.string.config_style_label)
            textSize = 12f
            setTextColor(getColor(R.color.text_muted))
        }
        styleValueTv = TextView(this).apply {
            text = prefs.getStyle(appWidgetId).label
            textSize = 16f
            setTextColor(getColor(R.color.text_primary))
        }
        labelCol.addView(nameTv)
        labelCol.addView(styleValueTv)
        val changeBtn = MaterialButton(this).apply {
            text = getString(R.string.config_change)
            setOnClickListener { pickStyle() }
        }
        row.addView(labelCol)
        row.addView(changeBtn)
        rows.addView(row)
    }

    private fun pickStyle() {
        val labels: Array<CharSequence> = WidgetStyle.ALL.map { it.label as CharSequence }.toTypedArray()
        val current = WidgetStyle.ALL.indexOfFirst { it.id == prefs.getStyle(appWidgetId).id }
        AlertDialog.Builder(this)
            .setTitle(R.string.config_style_pick)
            .setSingleChoiceItems(labels, current) { dialog, which ->
                val chosen = WidgetStyle.ALL[which]
                prefs.setStyle(appWidgetId, chosen)
                styleValueTv.text = chosen.label
                WidgetRenderer.update(this, appWidgetId, kind)
                dialog.dismiss()
            }
            .setNegativeButton(R.string.config_cancel_short, null)
            .show()
    }

    private fun lookupProvider(): ComponentName? {
        val mgr = AppWidgetManager.getInstance(this)
        return mgr.getAppWidgetInfo(appWidgetId)?.provider
    }

    private fun seedDefaultsIfNew() {
        if (prefs.isInitialized(appWidgetId)) return
        if (prefs.getSlot(appWidgetId, 1) == null) {
            prefs.setSlot(appWidgetId, 1, "Asia/Singapore")
            prefs.setSlot(appWidgetId, 2, "Europe/London")
            if (WidgetRenderer.maxSecondaries(kind) >= 3) {
                prefs.setSlot(appWidgetId, 3, "America/New_York")
            }
            if (WidgetRenderer.maxSecondaries(kind) >= 4) {
                prefs.setSlot(appWidgetId, 4, "Europe/Stockholm")
            }
        }
        prefs.markInitialized(appWidgetId)
    }

    private fun buildRow(slot: Int, primary: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8); bottomMargin = dp(8) }
        }

        val labelCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val nameTv = TextView(this).apply {
            text = if (primary) getString(R.string.config_main_slot)
                   else getString(R.string.config_secondary_slot_fmt, slot)
            textSize = 12f
            setTextColor(getColor(R.color.text_muted))
        }
        val valueTv = TextView(this).apply {
            textSize = 16f
            setTextColor(getColor(R.color.text_primary))
            typeface = android.graphics.Typeface.MONOSPACE
        }
        labelCol.addView(nameTv)
        labelCol.addView(valueTv)

        val changeBtn = MaterialButton(this).apply {
            text = getString(R.string.config_change)
            setOnClickListener { pickZoneFor(slot) }
        }
        val clearBtn = MaterialButton(this).apply {
            text = getString(R.string.config_clear_short)
            visibility = if (primary) View.GONE else View.VISIBLE
            setOnClickListener {
                prefs.setSlot(appWidgetId, slot, null)
                refreshValueText(slot)
                WidgetRenderer.update(this@WidgetConfigActivity, appWidgetId, kind)
            }
        }

        row.addView(labelCol)
        row.addView(changeBtn)
        row.addView(clearBtn)
        rows.addView(row)
        valueViews[slot] = valueTv
        refreshValueText(slot)
    }

    private fun refreshValueText(slot: Int) {
        val tv = valueViews[slot] ?: return
        if (slot != 0 && prefs.getSlot(appWidgetId, slot) == null) {
            tv.text = getString(R.string.config_slot_empty)
            return
        }
        val zoneId = prefs.resolvedZoneOrNull(appWidgetId, slot) ?: ZoneId.systemDefault().id
        val now = ZonedDateTime.now(ZoneId.of(zoneId))
        val cityLabel = if (slot == 0 && prefs.getSlot(appWidgetId, 0) == null)
            getString(R.string.widget_local)
        else ZoneCatalog.shortLabel(zoneId)
        tv.text = "$cityLabel  ·  ${now.format(timeFmt)}  ·  ${ZoneCatalog.offsetLabel(zoneId)}"
    }

    private fun pickZoneFor(slot: Int) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), 0)
        }
        val search = android.widget.EditText(this).apply {
            hint = getString(R.string.config_search_hint)
            inputType = InputType.TYPE_CLASS_TEXT
        }
        val list = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(360)
            )
        }

        val allIds = ZoneCatalog.allSorted
        val displayLabels = allIds.map { "${ZoneCatalog.shortLabel(it)}  —  $it" }
        val shown = ArrayList<Int>() // indices into allIds
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, shown.map { displayLabels[it] })
        list.adapter = adapter

        fun rebuild(query: String) {
            shown.clear()
            val q = query.trim().lowercase()
            if (q.isEmpty()) {
                allIds.indices.forEach { shown.add(it) }
            } else {
                for ((idx, id) in allIds.withIndex()) {
                    val label = ZoneCatalog.shortLabel(id).lowercase()
                    if (id.lowercase().contains(q) || label.contains(q)) shown.add(idx)
                }
            }
            (list.adapter as ArrayAdapter<String>).clear()
            (list.adapter as ArrayAdapter<String>).addAll(shown.map { displayLabels[it] })
            (list.adapter as ArrayAdapter<String>).notifyDataSetChanged()
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = rebuild(s?.toString().orEmpty())
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })
        rebuild("")

        container.addView(search)
        container.addView(list)

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (slot == 0) R.string.config_pick_main else R.string.config_pick_secondary)
            .setView(container)
            .setNegativeButton(R.string.config_cancel_short, null)
            .apply {
                // Only the main clock can follow the phone. Clearing a city
                // is done with its dedicated × button.
                if (slot == 0) {
                    setNeutralButton(R.string.config_use_phone_time) { _, _ ->
                        prefs.setSlot(appWidgetId, slot, null)
                        refreshValueText(slot)
                        WidgetRenderer.update(this@WidgetConfigActivity, appWidgetId, kind)
                    }
                }
            }
            .create()

        list.setOnItemClickListener { _, _, position, _ ->
            val id = allIds[shown[position]]
            prefs.setSlot(appWidgetId, slot, id)
            refreshValueText(slot)
            WidgetRenderer.update(this, appWidgetId, kind)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun onSave() {
        WidgetRenderer.update(this, appWidgetId, kind)
        val data = android.content.Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_OK, data)
        finish()
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()
}
