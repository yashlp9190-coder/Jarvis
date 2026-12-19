package com.example.device

import com.example.data.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class WeatherService {

    suspend fun fetchByCity(city: String): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(city.trim(), "UTF-8")
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
            val geoJson = JSONObject(httpGet(geoUrl))
            val results = geoJson.optJSONArray("results")
                ?: return@withContext Result.failure(IllegalArgumentException("City '$city' not found."))
            if (results.length() == 0) {
                return@withContext Result.failure(IllegalArgumentException("City '$city' not found."))
            }
            val first = results.getJSONObject(0)
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            val placeName = listOfNotNull(
                first.optString("name").takeIf { it.isNotBlank() },
                first.optString("country_code").takeIf { it.isNotBlank() }
            ).joinToString(", ")
            fetchByCoordinates(lat, lon, placeName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchByCoordinates(
        latitude: Double,
        longitude: Double,
        label: String = "Current Location"
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        try {
            val weatherUrl = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,is_day" +
                "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1"
            val json = JSONObject(httpGet(weatherUrl))
            val current = json.getJSONObject("current")
            val daily = json.optJSONObject("daily")
            val tempC = current.optDouble("temperature_2m", 0.0)
            val feelsC = current.optDouble("apparent_temperature", tempC)
            val humidity = current.optInt("relative_humidity_2m", 0)
            val windKmh = current.optDouble("wind_speed_10m", 0.0)
            val code = current.optInt("weather_code", 0)
            val isDay = current.optInt("is_day", 1) == 1
            val highC = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, tempC) ?: tempC
            val lowC = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, tempC) ?: tempC

            Result.success(
                WeatherSnapshot(
                    locationName = label,
                    tempC = tempC,
                    feelsLikeC = feelsC,
                    humidityPercent = humidity,
                    windKmh = windKmh,
                    highC = highC,
                    lowC = lowC,
                    condition = weatherCodeToLabel(code),
                    daytime = isDay,
                    latitude = latitude,
                    longitude = longitude
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("Weather server returned HTTP $code")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun weatherCodeToLabel(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Mixed Weather"
    }
}
