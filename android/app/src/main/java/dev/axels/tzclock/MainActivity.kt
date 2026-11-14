package dev.axels.tzclock

import android.Manifest
import androidx.activity.result.contract.ActivityResultContracts
import java.time.ZoneId
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.content.Intent
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import dev.axels.tzclock.data.*
import dev.axels.tzclock.widget.WidgetStyle
import dev.axels.tzclock.widget.WidgetPreviewConfig
import dev.axels.tzclock.widget.WidgetConfigActivity
import dev.axels.tzclock.ui.UiChrome
import com.google.android.material.button.MaterialButton
import androidx.appcompat.app.AppCompatActivity
import dev.axels.tzclock.databinding.ActivityMainBinding
import dev.axels.tzclock.widget.WidgetRenderer
import dev.axels.tzclock.widget.Wide4x2Widget

/**
 * Simple launcher screen. Explains the single 4x2 widget and refreshes any
 * already-installed widgets when the user opens the app after changing config.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    private var renderedKey: String?=null
    private val locationPermission=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refreshLocationWeather(true) }
    private var previewJob: Job?=null
    private var demoStyle=WidgetStyle.MIDNIGHT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        UiChrome.applyInsets(binding.root)
        binding.appVersion.text="v${BuildConfig.VERSION_NAME}"
        buildThemeChips()
        binding.locationWeather.setOnClickListener {
            if(LocationWeather.granted(this)) refreshLocationWeather(true)
            else locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
        }
        receiveAlbumShare(intent)
        binding.addWidget.setOnClickListener {
            val manager = AppWidgetManager.getInstance(this)
            val requested = runCatching {
                manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(
                    ComponentName(this, Wide4x2Widget::class.java), null, null
                )
            }.getOrDefault(false)
            binding.statusText.text = if (requested) {
                getString(R.string.main_confirm_widget)
            } else {
                getString(R.string.main_widget_picker_fallback, getString(R.string.app_name))
            }
        }
        binding.updateCenter.setOnClickListener {
            startActivity(android.content.Intent(this, UpdateCenterActivity::class.java))
        }
        dev.axels.tzclock.widget.WidgetRefreshWorker.schedule(this)
        binding.refreshAll.setOnClickListener {
            refreshAllWidgets()
            refreshLocationWeather(true)
            binding.statusText.text = "Refreshing weather and Google Photos…"
            renderPreview()
        }
        binding.openConfigSample.setOnClickListener {
            // Open config on the first installed widget of any size, if present.
            val mgr = AppWidgetManager.getInstance(this)
            val kinds = listOf(
                Pair(Wide4x2Widget::class.java, WidgetRenderer.KIND_WIDE_4X2)
            )
            for ((cls, kind) in kinds) {
                val ids = mgr.getAppWidgetIds(ComponentName(this, cls))
                if (ids.isNotEmpty()) {
                    val intent = android.content.Intent(this, dev.axels.tzclock.widget.WidgetConfigActivity::class.java).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, ids[0])
                        putExtra(WidgetRenderer.EXTRA_KIND, kind)
                    }
                    startActivity(intent)
                    return@setOnClickListener
                }
            }
            binding.statusText.text = getString(R.string.main_no_widget)
        }
    }

    override fun onResume() {
        super.onResume()
        routePendingAlbum()
        renderedKey=null
        refreshLocationWeather(false)
        previewJob?.cancel()
        previewJob=lifecycleScope.launch {
            while(isActive) { renderPreview();delay(30_000) }
        }
    }
    override fun onPause() { previewJob?.cancel();super.onPause() }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent);setIntent(intent);receiveAlbumShare(intent) }

    private fun widgetIds()=AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this,Wide4x2Widget::class.java))
    private fun renderPreview() {
        lifecycleScope.launch {
            val id=widgetIds().firstOrNull()
            val preview=if(id==null) WidgetPreviewConfig(demoStyle,WidgetOptions(),listOf(null,"Europe/Stockholm","Asia/Qatar","Asia/Singapore","Australia/Brisbane")) else null
            val prefs=WidgetPrefs(this@MainActivity)
            val zone=id?.let {prefs.resolvedZoneOrNull(it,0)} ?: ZoneId.systemDefault().id
            val place=LocationWeather.mainPlace(this@MainActivity,zone,id==null || prefs.getSlot(id,0)==null)
            val mainWeather=WeatherRepository(this@MainActivity).cached(place.key)
            binding.weatherSource.text=mainWeather?.sourceSummary() ?: "Weather: ${place.label} · awaiting fresh data"
            val photoOptions=id?.let {prefs.options(it)}
            val photoTick=if(id!=null && prefs.getStyle(id)==WidgetStyle.PHOTO && photoOptions?.rotate==true) System.currentTimeMillis()/(FeatureRules.rotationMinutes(photoOptions.rotationMinutes)*60_000) else 0
            val key=listOf(photoTick,id,preview,id?.let {prefs.getStyle(it)},id?.let {prefs.options(it)},id?.let {(0..4).map {slot->prefs.getSlot(it,slot)}},mainWeather,place.key).toString()
            if(key!=renderedKey) {
                val views=withContext(Dispatchers.IO) {WidgetRenderer.createViews(applicationContext,id ?: 0,preview)}
                binding.mainPreview.layoutParams=binding.mainPreview.layoutParams.apply {height=((if(id==null)190 else WidgetRenderer.widgetHeight(this@MainActivity,id).coerceIn(110,190))*resources.displayMetrics.density).toInt()}
                binding.mainPreview.removeAllViews()
                binding.mainPreview.addView(views.apply(applicationContext,binding.mainPreview),FrameLayout.LayoutParams(-1,-1))
                renderedKey=key
            }
            if(id!=null) {
                val options=WidgetPrefs(this@MainActivity).options(id)
                binding.statusText.text=if(options.googleAlbumUrl.isNotBlank()) SharedAlbumRepository(this@MainActivity).status(options.googleAlbumUrl) else "Tap your clock to choose a theme and set up your four cities."
            } else binding.statusText.text="Preview a theme, then add your clock to the home screen."
        }
    }
    private fun buildThemeChips() {
        for(style in WidgetStyle.ALL) binding.themeChips.addView(MaterialButton(this,null,com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text=when(style) {WidgetStyle.MIDNIGHT->"Midnight";WidgetStyle.DAYLIGHT->"Porcelain";WidgetStyle.MONO->"Mono";WidgetStyle.AURORA->"Aurora";WidgetStyle.PAPERCUT->"Warm";WidgetStyle.PHOTO->"Photo";WidgetStyle.WEATHER->"Live"}
            textSize=10f;isAllCaps=false;minWidth=0
            setPadding(18,0,18,0)
            layoutParams=LinearLayout.LayoutParams(-2,-1).apply {marginEnd=8}
            setOnClickListener {
                val id=widgetIds().firstOrNull()
                if(id==null) demoStyle=style else {
                    WidgetPrefs(this@MainActivity).setStyle(id,style)
                    lifecycleScope.launch(Dispatchers.IO) { WidgetRenderer.update(applicationContext,id) }
                    dev.axels.tzclock.widget.WidgetRefreshWorker.now(applicationContext)
                }
                renderPreview()
            }
        })
    }
    private fun receiveAlbumShare(intent: Intent) {
        if(intent.action!=Intent.ACTION_SEND) return
        val text=intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val candidate=Regex("https://(?:photos\\.app\\.goo\\.gl/[^\\s]+|photos\\.google\\.com/share/[^\\s]+)").find(text)?.value ?: text
        val url=runCatching { SharedAlbumParser.validateUrl(candidate) }.getOrNull() ?: return
        intent.removeExtra(Intent.EXTRA_TEXT)
        getSharedPreferences("pending_album",MODE_PRIVATE).edit().putString("url",url).apply()
        routePendingAlbum()
    }
    private fun routePendingAlbum() {
        val pending=getSharedPreferences("pending_album",MODE_PRIVATE)
        val url=pending.getString("url",null) ?: return
        val id=widgetIds().firstOrNull() ?: return
        pending.edit().remove("url").apply()
        startActivity(Intent(this,WidgetConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra(WidgetConfigActivity.EXTRA_GOOGLE_ALBUM_URL,url))
    }

    private fun refreshLocationWeather(force: Boolean) {
        val refresh={ lifecycleScope.launch {
            val id=widgetIds().firstOrNull();val prefs=WidgetPrefs(this@MainActivity)
            val zone=id?.let {prefs.resolvedZoneOrNull(it,0)} ?: ZoneId.systemDefault().id
            val place=LocationWeather.mainPlace(this@MainActivity,zone,id==null || prefs.getSlot(id,0)==null)
            withContext(Dispatchers.IO) {runCatching {WeatherRepository(applicationContext).refresh(place,force)}}
            if(id!=null) dev.axels.tzclock.widget.WidgetRefreshWorker.now(applicationContext)
            renderPreview()
        };Unit }
        if(LocationWeather.granted(this)) LocationWeather.request(this,refresh) else refresh()
    }

    private fun refreshAllWidgets() {
        dev.axels.tzclock.widget.WidgetRefreshWorker.now(this,forceWeather=true)
    }
}
