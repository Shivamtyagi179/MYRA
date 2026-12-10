package com.myra.app

import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class SatelliteSnapshot(val temperatureC: Double, val windKmh: Double, val weatherCode: Int, val fetchedAt: Long)

object SatelliteRepository {
    private const val ENDPOINT = "https://api.open-meteo.com/v1/forecast"

    fun fetch(latitude: Double, longitude: Double): Result<SatelliteSnapshot> = runCatching {
        val query = "?latitude=${"%.5f".format(Locale.US, latitude)}&longitude=${"%.5f".format(Locale.US, longitude)}" +
            "&current=temperature_2m,wind_speed_10m,weather_code&timezone=auto"
        val connection = (URL(ENDPOINT + query).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode !in 200..299) error("Weather source HTTP ${connection.responseCode}")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            SatelliteSnapshot(body.numberAfter("temperature_2m") ?: error("Missing temperature"), body.numberAfter("wind_speed_10m") ?: error("Missing wind"), body.numberAfter("weather_code")?.toInt() ?: error("Missing weather code"), System.currentTimeMillis())
        } finally { connection.disconnect() }
    }

    fun describe(code: Int): String = when (code) {
        0 -> "Clear sky"; 1, 2, 3 -> "Cloudy"; 45, 48 -> "Fog"; 51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"; 71, 73, 75, 77 -> "Snow"; 80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"; 95, 96, 99 -> "Thunderstorm"; else -> "Unknown conditions"
    }

    private fun String.numberAfter(key: String): Double? = Regex("\\\"${Regex.escape(key)}\\\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").find(this)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
}
