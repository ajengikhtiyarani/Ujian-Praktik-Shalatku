package com.example.shalatku.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_log")
data class PrayerLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val prayerName: String,
    val date: String,
    val isDone: Boolean
)
