package com.example.shalatku.data

import com.example.shalatku.Prayer
import com.example.shalatku.samplePrayers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
class PrayerRepository {

    suspend fun getReminder(): String =
        withContext(Dispatchers.IO) {
            try {
                RetrofitClient.api.getReminder(1).title
            } catch (e: IOException) {
                throw e
            }
        }
    suspend fun getPrayersFromApi(
        latitude: Double,
        longitude: Double,
        method: Int = 2,
        school: Int = 0
    ): List<Prayer> =
        withContext(Dispatchers.IO) {
            val today = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
            val response = AladhanClient.api.getTimings(today, latitude, longitude, method, school)
            val t = response.data.timings
            listOf(
                Prayer(name = "Subuh", time = t["Fajr"] ?: "--:--"),
                Prayer(name = "Dzuhur", time = t["Dhuhr"] ?: "--:--"),
                Prayer(name = "Ashar", time = t["Asr"] ?: "--:--"),
                Prayer(name = "Maghrib", time = t["Maghrib"] ?: "--:--"),
                Prayer(name = "Isya", time = t["Isha"] ?: "--:--"),
            )
        }

    fun getFallbackPrayers(): List<Prayer> = samplePrayers

    suspend fun getQiblaDirection(latitude: Double, longitude: Double): Double =
        withContext(Dispatchers.IO) {
            AladhanClient.api.getQibla(latitude, longitude).data.direction
        }
}
