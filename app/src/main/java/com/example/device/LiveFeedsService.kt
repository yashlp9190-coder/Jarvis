package com.example.device

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class NewsHeadline(val title: String, val source: String, val link: String)
data class AirQualitySnapshot(val usAqi: Int, val pm25: Double, val pm10: Double, val ozone: Double, val label: String)
data class SunUvSnapshot(val sunrise: String, val sunset: String, val uvMax: Double)
data class DictResult(val word: String, val phonetic: String, val definitions: List<String>, val synonyms: List<String>)

class LiveFeedsService {

    private fun httpGet(urlStr: String, timeoutMs: Int = 10_000): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            requestMethod = "GET"
            setRequestProperty("User-Agent", "JarvisAndroid/1.0")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            body
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchNews(topic: String = "India"): Result<List<NewsHeadline>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode(topic.ifBlank { "India" }, "UTF-8")
            val xml = httpGet("https://news.google.com/rss/search?q=$q&hl=en-IN&gl=IN&ceid=IN:en")
            val items = mutableListOf<NewsHeadline>()
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(StringReader(xml))
            var inItem = false
            var tag = ""
            var title = ""
            var link = ""
            var source = ""
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT && items.size < 15) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        tag = parser.name
                        if (tag == "item") {
                            inItem = true; title = ""; link = ""; source = ""
                        }
                    }
                    XmlPullParser.TEXT -> if (inItem) {
                        val txt = parser.text.orEmpty().trim()
                        if (txt.isNotEmpty()) when (tag) {
                            "title" -> title += txt
                            "link" -> link += txt
                            "source" -> source += txt
                        }
                    }
                    XmlPullParser.END_TAG -> if (parser.name == "item" && inItem) {
                        inItem = false
                        if (title.isNotBlank()) items += NewsHeadline(title.trim(), source.ifBlank { "News" }, link.trim())
                    }
                }
                event = parser.next()
            }
            if (items.isEmpty()) throw IllegalStateException("No news items found.")
            items
        }
    }

    suspend fun fetchExchangeRate(from: String, to: String, amount: Double): Result<Double> = withContext(Dispatchers.IO) {
        runCatching {
            val body = httpGet("https://open.er-api.com/v6/latest/${from.uppercase()}")
            val rates = JSONObject(body).getJSONObject("rates")
            val rate = rates.getDouble(to.uppercase())
            amount * rate
        }
    }

    suspend fun fetchAirQualityAndSun(cityOrLatLon: Pair<Double, Double>? = null, city: String = "Delhi"): Result<Pair<AirQualitySnapshot, SunUvSnapshot>> = withContext(Dispatchers.IO) {
        runCatching {
            val (lat, lon) = cityOrLatLon ?: run {
                val enc = URLEncoder.encode(city.ifBlank { "Delhi" }, "UTF-8")
                val geo = JSONObject(httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$enc&count=1"))
                val res = geo.getJSONArray("results").getJSONObject(0)
                res.getDouble("latitude") to res.getDouble("longitude")
            }
            val aqJson = JSONObject(
                httpGet("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon&current=us_aqi,pm2_5,pm10,ozone")
            )
            val cur = aqJson.getJSONObject("current")
            val aqi = cur.optInt("us_aqi", 0)
            val aqLabel = when {
                aqi <= 50 -> "Good"
                aqi <= 100 -> "Moderate"
                aqi <= 150 -> "Sensitive"
                aqi <= 200 -> "Unhealthy"
                else -> "Very Unhealthy"
            }
            val aq = AirQualitySnapshot(aqi, cur.optDouble("pm2_5", 0.0), cur.optDouble("pm10", 0.0), cur.optDouble("ozone", 0.0), aqLabel)

            val sunJson = JSONObject(
                httpGet("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&daily=sunrise,sunset,uv_index_max&timezone=auto&forecast_days=1")
            )
            val daily = sunJson.getJSONObject("daily")
            val sunrise = daily.getJSONArray("sunrise").optString(0).substringAfter("T", "—")
            val sunset = daily.getJSONArray("sunset").optString(0).substringAfter("T", "—")
            val uv = daily.getJSONArray("uv_index_max").optDouble(0, 0.0)
            aq to SunUvSnapshot(sunrise, sunset, uv)
        }
    }

    suspend fun lookupWord(word: String): Result<DictResult> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = URLEncoder.encode(word.trim().lowercase(), "UTF-8")
            val arr = JSONArray(httpGet("https://api.dictionaryapi.dev/api/v2/entries/en/$clean"))
            val obj = arr.getJSONObject(0)
            val phonetic = obj.optString("phonetic", "")
            val defs = mutableListOf<String>()
            val syns = mutableListOf<String>()
            val meanings = obj.optJSONArray("meanings") ?: JSONArray()
            for (i in 0 until meanings.length()) {
                val m = meanings.getJSONObject(i)
                val pos = m.optString("partOfSpeech", "")
                val dArr = m.optJSONArray("definitions") ?: JSONArray()
                for (j in 0 until dArr.length().coerceAtMost(2)) {
                    defs += "[$pos] " + dArr.getJSONObject(j).optString("definition")
                }
                val sArr = m.optJSONArray("synonyms") ?: JSONArray()
                for (k in 0 until sArr.length().coerceAtMost(6)) syns += sArr.optString(k)
            }
            DictResult(obj.optString("word", word), phonetic, defs.take(6), syns.distinct().take(8))
        }
    }
}
