package com.example.expressivewidgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherWidgetsTest {
    @Test
    fun mapsWeatherCodesToConditionsAndSymbols() {
        assertEquals(
            WeatherCondition(R.string.weather_clear_sky, "☀"),
            weatherCondition(0)
        )
        assertEquals(
            WeatherCondition(R.string.weather_overcast, "☁"),
            weatherCondition(3)
        )
        assertEquals(
            WeatherCondition(R.string.weather_thunderstorm, "⛈"),
            weatherCondition(95)
        )
    }

    @Test
    fun mapsUnknownWeatherCodesToUnavailable() {
        assertEquals(
            WeatherCondition(R.string.weather_unavailable, "—"),
            weatherCondition(-1)
        )
    }
}
