package com.example.shalatku.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
val Context.dataStore by preferencesDataStore(name = "shalatku_settings")

object ShalatkuPreferencesKeys {
    val ROUND_SIZE = intPreferencesKey("round_size")
    val SHOW_REMINDER_BADGE = booleanPreferencesKey("show_reminder_badge")
    val MADHAB = intPreferencesKey("madhab")
    val CALCULATION_METHOD = intPreferencesKey("calculation_method")
    val ADZAN_NOTIFICATIONS_ENABLED = booleanPreferencesKey("adzan_notifications_enabled")
}
