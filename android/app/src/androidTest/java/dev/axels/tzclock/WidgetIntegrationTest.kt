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
                    prefs.setSlot(id, 0, "Etc/GMT+3"); prefs.setSlot(id, 1, "Europe/Stockholm")
                    for (style in WidgetStyle.ALL) {
                        prefs.setStyle(id, style)
                        prefs.setOptions(id, WidgetOptions(weather=true, dateFormat="short", photos=listOf("content://missing/photo")))
                        val view = WidgetRenderer.createViews(context, id).apply(context, FrameLayout(context))
                        assertEquals("Etc/GMT+3", view.findViewById<TextClock>(R.id.mainTime).timeZone)
                        assertEquals("EEE · d MMM", view.findViewById<TextClock>(R.id.mainDay).format24Hour)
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
        val zone="Pacific/Kiritimati"; val previous=cache.getString(zone,null)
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
    @Test fun mainClockAppearanceAndFullWeatherFitAndPersist() {
        val id=991005;val prefs=WidgetPrefs(context)
        val cache=context.getSharedPreferences("weather_cache",0)
        val previous=cache.getString("Pacific/Kiritimati",null)
        cache.edit().putString("Pacific/Kiritimati",org.json.JSONObject().put("temp",33.0).put("code",61).put("day",true).put("fetched",System.currentTimeMillis()).toString()).commit()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                try {
                    val provider=android.appwidget.AppWidgetManager.getInstance(context).installedProviders.first { it.provider.packageName==context.packageName && it.provider.className==Wide4x2Widget::class.java.name }
                    assertEquals("Provider must stay two-row sized",110*activity.resources.displayMetrics.density,provider.minHeight.toFloat(),1f)
                    prefs.setSlot(id,0,"Pacific/Kiritimati")
                    val faces=mutableSetOf<android.graphics.Typeface>()
                    for(widgetHeight in listOf(110,180)) for(font in ClockAppearance.fonts) for(size in ClockAppearance.sizes) {
                        val options=WidgetOptions(mainWeatherDisplay="condition",mainClockFont=font,mainClockSize=size,use24Hour=false,dateFormat="dayDateYear")
                        prefs.setOptions(id,options)
                        assertEquals(options,prefs.options(id))
                        val view=WidgetRenderer.createViews(context,id,WidgetPreviewConfig(WidgetStyle.DEFAULT,options,listOf("Pacific/Kiritimati",null,null,null,null),widgetHeight)).apply(context,FrameLayout(context))
                        val density=activity.resources.displayMetrics.density
                        val width=(250*density).toInt();val height=(widgetHeight*density).toInt()
                        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY))
                        view.layout(0,0,width,height)
                        val clock=view.findViewById<TextClock>(R.id.mainTime)
                        assertTrue("Main time must fit $font/$size",clock.paint.measureText(clock.text.toString())<=clock.width+1)
                        assertEquals(ClockAppearance.sizeSp(size)*activity.resources.displayMetrics.scaledDensity,clock.autoSizeMaxTextSize.toFloat(),1f)
                        assertEquals((if(size=="extraLarge") 0 else if(widgetHeight<150) 4 else 12)*density,view.findViewById<View>(R.id.widgetRoot).paddingStart.toFloat(),1f)
                        faces.add(clock.typeface)
                        assertTrue("Main clock must fit vertically",clock.layout.height<=clock.height-clock.compoundPaddingTop-clock.compoundPaddingBottom+1)
                        val badge=view.findViewById<TextView>(R.id.weatherText)
                        assertTrue(badge.text.contains("33\u00b0C (Light rain)"))
                        assertEquals("Condition must stay visible with a long date",0,badge.layout.getEllipsisCount(0))
                        assertTrue("Full condition must fit",badge.paint.measureText(badge.text.toString())<=badge.width+1)
                        val date=view.findViewById<TextClock>(R.id.mainDay)
                        assertEquals("Date and weather stay in a single horizontal caption",LinearLayout.HORIZONTAL,(badge.parent as LinearLayout).orientation)
                        assertSame(date.parent,badge.parent)
                        assertEquals(1,badge.layout.lineCount)
                        assertEquals(1,date.layout.lineCount)
                        assertFalse("Location must not be appended to weather",badge.text.toString().contains("Kiritimati",true))
                    }
                    assertEquals("Each font should use its own typeface",4,faces.size)
                    prefs.setOptions(id,WidgetOptions(mainWeatherDisplay="hidden"))
                    val hidden=WidgetRenderer.createViews(context,id).apply(context,FrameLayout(context))
                    assertEquals(View.GONE,hidden.findViewById<View>(R.id.weatherText).visibility)
                } finally {
                    prefs.clear(id)
                    cache.edit().apply {if(previous==null)remove("Pacific/Kiritimati") else putString("Pacific/Kiritimati",previous)}.commit()
                }
            }
        }
    }

    @Test fun weatherBackgroundMovesContinuouslyInFocusedRemoteViews() {
        val id=991006;val prefs=WidgetPrefs(context)
        val cache=context.getSharedPreferences("weather_cache",0)
        val previous=cache.getString("Pacific/Kiritimati",null)
        try {
            prefs.setSlot(id,0,"Pacific/Kiritimati");prefs.setStyle(id,WidgetStyle.WEATHER)
            for((slot,zone) in listOf("Europe/Stockholm","Asia/Qatar","Asia/Singapore","Australia/Brisbane").withIndex()) prefs.setSlot(id,slot+1,zone)
            prefs.setOptions(id,WidgetOptions(mainWeatherDisplay="condition"))
            for(code in listOf(61,3)) {
                cache.edit().putString("Pacific/Kiritimati",org.json.JSONObject().put("temp",33.0).put("code",code).put("day",true).put("fetched",System.currentTimeMillis()).toString()).commit()
                ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                    lateinit var image: ImageView
                    lateinit var host: FrameLayout
                    var density=1f
                    val location=IntArray(2)
                    scenario.onActivity { activity ->
                        density=activity.resources.displayMetrics.density
                        val width=(320*density).toInt();val height=(160*density).toInt()
                        host=FrameLayout(activity).apply {setPadding(0,(50*density).toInt(),0,0)}
                        val rendered=WidgetRenderer.createViews(context,id,WidgetPreviewConfig(WidgetStyle.WEATHER,prefs.options(id),(0..4).map {prefs.getSlot(id,it)},110)).apply(context,host)
                        host.addView(rendered,FrameLayout.LayoutParams(-1,-1))
                        activity.addContentView(host,android.view.ViewGroup.LayoutParams(width,height))
                        host.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY))
                        host.layout(0,0,width,height)
                        image=rendered.findViewById(R.id.photoBackground)
                    }
                    Thread.sleep(800)
                    scenario.onActivity {
                        image.getLocationOnScreen(location)
                        val current=image.drawable.current
                        assertTrue("Focused widget must start a native vector animator: ${image.drawable.state.joinToString()} / $current",current is android.graphics.drawable.AnimatedVectorDrawable)
                        assertTrue((current as android.graphics.drawable.AnimatedVectorDrawable).isRunning)
                    }
                    var previousFrame: android.graphics.Bitmap?=null
                    var changed=0
                    for(sample in 0..5) {
                        Thread.sleep(50)
                        val screenshot=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                        val frame=android.graphics.Bitmap.createBitmap(screenshot,location[0]+(2*density).toInt(),location[1]+(2*density).toInt(),image.width-(4*density).toInt(),image.height-(4*density).toInt())
                        previousFrame?.let { if(!it.sameAs(frame))changed++;it.recycle() }
                        previousFrame=frame
                        if(sample==0 || sample==5) {
                            val whole=android.graphics.Bitmap.createBitmap(screenshot,location[0],location[1],image.width,image.height)
                            java.io.File(context.filesDir,"native-vector-$code-$sample.png").outputStream().use { whole.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
                            whole.recycle()
                        }
                        screenshot.recycle()
                    }
                    previousFrame?.recycle()
                    assertTrue("Weather $code must advance smoothly across samples; changed=$changed",changed>=4)
                    scenario.onActivity {
                        (image.drawable.current as? android.graphics.drawable.Animatable)?.stop()
                        (host.parent as? android.view.ViewGroup)?.removeView(host)
                    }
                }
            }
        } finally {
            prefs.clear(id)
            cache.edit().apply {if(previous==null)remove("Pacific/Kiritimati") else putString("Pacific/Kiritimati",previous)}.commit()
        }
    }
    @Test fun changingFontRejectsReapplyingTheOldClockLayout() {
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT>=31)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val parent=FrameLayout(activity)
                fun views(font: String)=WidgetRenderer.createViews(context,991007,
                    WidgetPreviewConfig(WidgetStyle.MIDNIGHT,WidgetOptions(mainClockFont=font),listOf("Etc/GMT+3",null,null,null,null),110))
                var current=views("jetbrains").apply(activity,parent)
                var previous=current.findViewById<TextClock>(R.id.mainTime).typeface
                for(font in listOf("serif","manrope","sans","jetbrains")) {
                    val next=views(font)
                    var rejected=false
                    try {next.reapply(activity,current)} catch(expected: RuntimeException) {rejected=true}
                    assertTrue("A launcher must reinflate the font layout instead of retaining the old typeface: $font",rejected)
                    current=next.apply(activity,parent)
                    val actual=current.findViewById<TextClock>(R.id.mainTime).typeface
                    assertNotEquals(previous,actual)
                    next.reapply(activity,current)
                    assertEquals(actual,current.findViewById<TextClock>(R.id.mainTime).typeface)
                    previous=actual
                }
            }
        }
    }

    @Test fun widgetFontsMatchInRestrictedLauncherContext() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val restricted=activity.createPackageContext(context.packageName,android.content.Context.CONTEXT_RESTRICTED)
                assertTrue(restricted.isRestricted)
                for(font in ClockAppearance.fonts) {
                    val views=WidgetRenderer.createViews(context,991008,
                        WidgetPreviewConfig(WidgetStyle.MIDNIGHT,WidgetOptions(mainClockFont=font),listOf("Etc/GMT+3",null,null,null,null),110))
                    val preview=views.apply(activity,FrameLayout(activity)).findViewById<TextClock>(R.id.mainTime)
                    val widget=views.apply(restricted,FrameLayout(restricted)).findViewById<TextClock>(R.id.mainTime)
                    assertEquals("Preview and launcher must load the same font: $font",preview.typeface,widget.typeface)
                }
            }
        }
    }

    @Test fun extraLargeUsesTheReclaimedClockArea() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val density=activity.resources.displayMetrics.density
                for(heightDp in listOf(110,140,180)) {
                    val sizes=mutableMapOf<String,Float>()
                    for(size in listOf("normal","extraLarge")) {
                        val options=WidgetOptions(mainClockSize=size,mainWeatherDisplay="condition")
                        val view=WidgetRenderer.createViews(context,991009,
                            WidgetPreviewConfig(WidgetStyle.MIDNIGHT,options,listOf("Pacific/Kiritimati",null,null,null,null),heightDp)).apply(activity,FrameLayout(activity))
                        val width=(320*density).toInt();val height=(heightDp*density).toInt()
                        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY))
                        view.layout(0,0,width,height)
                        val clock=view.findViewById<TextClock>(R.id.mainTime)
                        sizes[size]=clock.textSize
                        fun containsLocation(v: View): Boolean = (v is TextView && v.text.toString().contains("Kiritimati",true)) ||
                            (v is android.view.ViewGroup && (0 until v.childCount).any {containsLocation(v.getChildAt(it))})
                        assertFalse("Location must not appear on the widget",containsLocation(view))
                        if(size=="extraLarge") {
                            assertEquals(0,view.findViewById<View>(R.id.widgetRoot).paddingStart)
                            assertEquals(0,clock.top)
                            val divider=view.findViewById<View>(R.id.dividerMain).layoutParams as android.view.ViewGroup.MarginLayoutParams
                            assertEquals(0,divider.topMargin);assertEquals(0,divider.bottomMargin)
                            val bitmap=android.graphics.Bitmap.createBitmap(width,height,android.graphics.Bitmap.Config.ARGB_8888)
                            view.draw(android.graphics.Canvas(bitmap))
                            java.io.File(context.filesDir,"extra-large-$heightDp.png").outputStream().use {bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
                            bitmap.recycle()
                        }
                    }
                    assertTrue("Extra large must visibly exceed default at $heightDp dp",sizes.getValue("extraLarge")>sizes.getValue("normal")*1.15f)
                }
            }
        }
    }

}
