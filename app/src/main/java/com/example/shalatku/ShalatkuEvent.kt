package com.example.shalatku

sealed interface ShalatkuEvent {
    data class PrayerToggled(val name: String) : ShalatkuEvent
    data object PrayersCleared : ShalatkuEvent
    data class DaySelected(val index: Int) : ShalatkuEvent
    data object TasbihIncremented : ShalatkuEvent
    data object TasbihReset : ShalatkuEvent
    data class RoundSizeSelected(val size: Int) : ShalatkuEvent
    data object DataLoadRequested : ShalatkuEvent
    data object RefreshLocationRequested : ShalatkuEvent
    data object QiblaLoadRequested : ShalatkuEvent
    data class MadhabSelected(val madhab: Int) : ShalatkuEvent
    data class CalculationMethodSelected(val method: Int) : ShalatkuEvent
    data class AdzanNotificationsToggled(val enabled: Boolean) : ShalatkuEvent
}
