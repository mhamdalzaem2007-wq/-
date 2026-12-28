package com.example.prayerreminder

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object PrayerApi {

    suspend fun fetchTimings(city: String, country: String, method: Int = 5): Result<PrayerTimings> =
        withContext(Dispatchers.IO) {
            try {
                val encodedCity = URLEncoder.encode(city.trim(), "UTF-8")
                val encodedCountry = URLEncoder.encode(country.trim(), "UTF-8")
                val urlStr =
                    "https://api.aladhan.com/v1/timingsByCity?city=$encodedCity&country=$encodedCountry&method=$method"

                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 15000
                }

                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    .bufferedReader()
                    .use { it.readText() }
                conn.disconnect()

                if (code !in 200..299) {
                    return@withContext Result.failure(Exception("خطأ في الخادم ($code)"))
                }

                val root = JSONObject(body)
                val timings = root.getJSONObject("data").getJSONObject("timings")

                Result.success(
                    PrayerTimings(
                        Fajr = cleanTime(timings.optString("Fajr", "05:00")),
                        Dhuhr = cleanTime(timings.optString("Dhuhr", "12:00")),
                        Asr = cleanTime(timings.optString("Asr", "15:30")),
                        Maghrib = cleanTime(timings.optString("Maghrib", "18:00")),
                        Isha = cleanTime(timings.optString("Isha", "19:30"))
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun cleanTime(raw: String): String {
        return raw.substringBefore(" ").trim()
    }
}
