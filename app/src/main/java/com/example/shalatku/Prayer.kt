package com.example.shalatku

import java.time.LocalTime
import java.time.format.DateTimeFormatter
data class Prayer(val name: String, val time: String)

val samplePrayers = listOf(
    Prayer("Subuh", "04:35"),
    Prayer("Dzuhur", "11:50"),
    Prayer("Ashar", "15:10"),
    Prayer("Maghrib", "17:55"),
    Prayer("Isya", "19:05"),
)

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
fun nextPrayerName(prayers: List<Prayer>, now: LocalTime = LocalTime.now()): String? {
    val upcoming = prayers
        .mapNotNull { prayer ->
            runCatching { LocalTime.parse(prayer.time, timeFormatter) }.getOrNull()?.let { prayer to it }
        }
        .filter { (_, time) -> time.isAfter(now) }
        .minByOrNull { (_, time) -> time }
    return upcoming?.first?.name ?: prayers.firstOrNull()?.name
}
