package dev.axels.tzclock

import dev.axels.tzclock.data.WeatherRepository
import dev.axels.tzclock.model.CityWeather
import dev.axels.tzclock.model.DateFormatStyle
import dev.axels.tzclock.model.TempUnit
import dev.axels.tzclock.model.WidgetConfig
import dev.axels.tzclock.model.WidgetTheme
import dev.axels.tzclock.model.ZoneFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class WidgetModelsTest {

    @Test
    fun shortCityLabelFormatsCleanly() {
        assertEquals("STOCKHOLM", ZoneFormatter.shortCityLabel("Europe/Stockholm"))
        assertEquals("NEW YORK", ZoneFormatter.shortCityLabel("America/New_York"))
        assertEquals("LOCAL", ZoneFormatter.shortCityLabel(null))
    }

    @Test
    fun temperatureFormattingConvertsCelsiusToFahrenheit() {
        val weather = CityWeather(
            tempC = 20,
            conditionLabel = "Sunny",
            iconEmoji = "☀️",
            bgStartColor = 0,
            bgEndColor = 0
        )
        assertEquals("20°C", weather.formattedTemp(TempUnit.CELSIUS))
        assertEquals("68°F", weather.formattedTemp(TempUnit.FAHRENHEIT))
    }

    @Test
    fun defaultWidgetHasFourSecondaryCities() {
        val cfg = WidgetConfig(widgetId = 1)
        assertEquals(4, cfg.secondaryZones.size)
        assertEquals(WidgetTheme.MIDNIGHT, cfg.theme)
        assertTrue(cfg.use24Hour)
    }

    @Test
    fun weatherCodeMappingHandlesRain() {
        val rain = WeatherRepository.mapWeatherCode(15, 61, isNight = false)
        assertEquals("Rain", rain.conditionLabel)
    }

    @Test
    fun dateHeaderFormatsWithoutThrowing() {
        val out = ZoneFormatter.formatDateHeader("UTC", DateFormatStyle.WEEKDAY_DATE, true, Instant.EPOCH)
        assertTrue(out.contains("THURSDAY"))
    }
}
