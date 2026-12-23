package com.example.shalatku

import kotlinx.serialization.Serializable
@Serializable
object Home

@Serializable
object Tracker

@Serializable
object Tasbih

@Serializable
object Log

@Serializable
object Qibla

@Serializable
object Settings

@Serializable
data class PrayerDetail(val name: String)
