package dev.axels.tzclock

import android.widget.*
import android.view.View
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ActivityScenario
import dev.axels.tzclock.data.*
import dev.axels.tzclock.widget.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetIntegrationTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun legacySettingsSurviveAndOptionsRoundTrip() {
        val prefs = WidgetPrefs(context); val id = 991001
        try {
            prefs.setSlot(id, 1, "Asia/Bangkok"); prefs.setStyle(id, WidgetStyle.DAYLIGHT)
            val options = WidgetOptions(dateFormat="short", weather=true, unit="F", photos=listOf("content://photo/1", "content://photo/2"), dim=70, blur=true)
            prefs.setOptions(id, options)
            assertEquals(options, WidgetPrefs(context).options(id))
            assertEquals("Asia/Bangkok", prefs.getSlot(id, 1))
            assertEquals(WidgetStyle.DAYLIGHT, prefs.getStyle(id))
            prefs.clear(id)
            assertEquals(WidgetOptions(), prefs.options(id))
        } finally { prefs.clear(id) }
    }
    @Test fun remoteViewsApplyEveryThemeWithoutFakeWeather() {
        val id = 991002; val prefs = WidgetPrefs(context)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                try {
                    prefs.setSlot(id, 0, "Asia/Bangkok"); prefs.setSlot(id, 1, "Europe/Stockholm")
                    for (style in WidgetStyle.ALL) {
                        prefs.setStyle(id, style)
                        prefs.setOptions(id, WidgetOptions(weather=true, dateFormat="short", photos=listOf("content://missing/photo")))
                        val view = WidgetRenderer.createViews(context, id).apply(context, FrameLayout(context))
                        assertEquals("Asia/Bangkok", view.findViewById<TextClock>(R.id.mainTime).timeZone)
                        assertEquals("dd/MM/yyyy", view.findViewById<TextClock>(R.id.mainDay).format24Hour)
                        assertEquals(View.INVISIBLE, view.findViewById<View>(R.id.secRow4).visibility)
                        assertTrue(view.findViewById<TextView>(R.id.weatherText).text.contains("Weather unavailable"))
                    }
                } finally { prefs.clear(id) }
            }
        }
    }
    @Test fun minimumWidth12HourClockFitsAndSnapshotsRender() {
        val id=991003; val prefs=WidgetPrefs(context)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                try {
                    prefs.setSlot(id,0,"Asia/Bangkok")
                    for (i in 1..4) prefs.setSlot(id,i,"Europe/Stockholm")
                    prefs.setOptions(id,WidgetOptions(use24Hour=false,dateFormat="dayDateYear"))
                    for (style in WidgetStyle.ALL) {
                        prefs.setStyle(id,style)
                        val view=WidgetRenderer.createViews(context,id).apply(context,FrameLayout(context))
                        val scale=activity.resources.displayMetrics.density
                        val width=(250*scale).toInt(); val height=(180*scale).toInt()
                        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY))
                        view.layout(0,0,width,height)
                        val clock=view.findViewById<TextClock>(R.id.sec1Time)
                        assertTrue("12-hour time must fit: ${clock.text}, width=${clock.width}, font=${clock.textSize}", clock.paint.measureText(clock.text.toString()) <= clock.width + 1)
                        val bitmap=android.graphics.Bitmap.createBitmap(width,height,android.graphics.Bitmap.Config.ARGB_8888)
                        view.draw(android.graphics.Canvas(bitmap))
                        java.io.File(context.filesDir,"preview-${style.id}.png").outputStream().use {
                            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)
                        }
                        bitmap.recycle()
                    }
                } finally { prefs.clear(id) }
            }
        }
    }
    @Test fun expiredWeatherIsNotDisplayedAsCurrent() {
        val cache=context.getSharedPreferences("weather_cache",0)
        val json=org.json.JSONObject().put("temp",31.0).put("code",95).put("day",true).put("fetched",System.currentTimeMillis()-7_200_001)
        cache.edit().putString("test/expired",json.toString()).commit()
        assertNull(WeatherRepository(context).cached("test/expired"))
        cache.edit().remove("test/expired").commit()
    }
    @Test fun liveWeatherScenesApplyAndRespectSelectedUnit() {
        val cache=context.getSharedPreferences("weather_cache",0)
        val zone="Asia/Bangkok"; val previous=cache.getString(zone,null)
        val id=991004; val prefs=WidgetPrefs(context)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                try {
                    prefs.setSlot(id,0,zone); prefs.setStyle(id,WidgetStyle.WEATHER)
                    prefs.setOptions(id,WidgetOptions(unit="F"))
                    for (code in listOf(0,1,3,45,61,71,95)) {
                        val json=org.json.JSONObject().put("temp",30.0).put("code",code).put("day",true).put("fetched",System.currentTimeMillis())
                        cache.edit().putString(zone,json.toString()).commit()
                        val view=WidgetRenderer.createViews(context,id).apply(context,FrameLayout(context))
                        assertTrue("Rendered weather: ${view.findViewById<TextView>(R.id.weatherText).text}", view.findViewById<TextView>(R.id.weatherText).text.contains("86\u00b0F"))
                        assertNotNull(view.findViewById<ImageView>(R.id.photoBackground).drawable)
                    }
                    val night=WeatherBackground.bitmap(context,Weather(10.0,0,false,System.currentTimeMillis()))
                    assertEquals(640,night.width); assertEquals(320,night.height); night.recycle()
                } finally {
                    prefs.clear(id)
                    cache.edit().apply { if(previous==null) remove(zone) else putString(zone,previous) }.commit()
                }
            }
        }
    }
}
