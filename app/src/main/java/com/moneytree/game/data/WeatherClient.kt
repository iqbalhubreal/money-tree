package com.moneytree.game.data

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Pure parsing, kept separate so it can be unit tested. */
object WeatherParser {
    // WMO weather codes: drizzle/rain/freezing rain (51-67), rain showers (80-82), thunderstorm (95-99).
    private val rainCodes: Set<Int> = ((51..67) + (80..82) + (95..99)).toSet()

    /** True if it is raining, false if not, null if the response could not be understood. */
    fun isRaining(json: String): Boolean? {
        return try {
            val current = Json.parseToJsonElement(json).jsonObject["current"]?.jsonObject ?: return null
            val rain = current["rain"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val precipitation = current["precipitation"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val code = current["weather_code"]?.jsonPrimitive?.intOrNull
            rain > 0.0 || precipitation > 0.0 || (code != null && code in rainCodes)
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Asks the weather service whether it is raining at a point.
 * The URL and optional API key come from game_config.json so the provider is easy to swap.
 */
class WeatherClient(private val baseUrl: String, private val apiKey: String) {

    suspend fun isRaining(lat: Double, lon: Double): Boolean? = withContext(Dispatchers.IO) {
        try {
            val key = if (apiKey.isNotBlank()) "&apikey=$apiKey" else ""
            val url = URL("$baseUrl?latitude=$lat&longitude=$lon&current=rain,precipitation,weather_code$key")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            try {
                if (conn.responseCode !in 200..299) null
                else WeatherParser.isRaining(conn.inputStream.bufferedReader().use { it.readText() })
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }
}
