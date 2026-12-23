package com.example.shalatku

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.coroutines.cancellation.CancellationException
import com.example.shalatku.data.LocationProvider
import com.example.shalatku.data.LocationSource
import com.example.shalatku.data.PrayerCalculationSettingsRepository
import com.example.shalatku.data.PrayerLogDao
import com.example.shalatku.data.PrayerLogEntry
import com.example.shalatku.data.PrayerRepository
import com.example.shalatku.data.RoundSizeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class ShalatkuViewModel(
    private val dao: PrayerLogDao,
    private val settingsRepository: RoundSizeRepository,
    private val calculationSettingsRepository: PrayerCalculationSettingsRepository,
    private val locationProvider: LocationSource,
    private val repository: PrayerRepository = PrayerRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShalatkuUiState(reminder = dailyReminder()))
    val uiState: StateFlow<ShalatkuUiState> = _uiState.asStateFlow()

    private val today: String get() = LocalDate.now().toString()
    private val last7Days: List<String> get() = (0..6).map { LocalDate.now().minusDays(it.toLong()).toString() }

    init {
        viewModelScope.launch {
            dao.observeByDate(today)
                .catch { showError("Couldn't read today's prayer log.") }
                .collect { entries ->
                    val done = entries.filter { it.isDone }.map { it.prayerName }
                    _uiState.update { it.copy(donePrayers = done) }
                }
        }
        viewModelScope.launch {
            val dates = last7Days.reversed()
            dao.observeByDates(dates)
                .catch { showError("Couldn't read the 7-day prayer history.") }
                .collect { entries ->
                    val doneSet = entries.filter { it.isDone }.map { it.prayerName to it.date }.toSet()
                    val cells = _uiState.value.prayers.flatMapIndexed { prayerIndex, prayer ->
                        dates.mapIndexed { dayIndex, date ->
                            LogCell(
                                id = prayerIndex * dates.size + dayIndex,
                                done = (prayer.name to date) in doneSet
                            )
                        }
                    }
                    _uiState.update { it.copy(weekLog = cells) }
                }
        }
        viewModelScope.launch {
            settingsRepository.roundSize.collect { size ->
                _uiState.update { it.copy(roundSize = size) }
            }
        }
        viewModelScope.launch {
            calculationSettingsRepository.madhab.collect { m -> _uiState.update { it.copy(madhab = m) } }
        }
        viewModelScope.launch {
            calculationSettingsRepository.calculationMethod.collect { c ->
                _uiState.update { it.copy(calculationMethod = c) }
            }
        }
        viewModelScope.launch {
            calculationSettingsRepository.adzanNotificationsEnabled.collect { e ->
                _uiState.update { it.copy(adzanNotificationsEnabled = e) }
            }
        }
        viewModelScope.launch {
            combine(calculationSettingsRepository.madhab, calculationSettingsRepository.calculationMethod) { m, c -> m to c }
                .drop(1)
                .collect { loadPrayers() }
        }
    }

    fun onEvent(event: ShalatkuEvent) {
        when (event) {
            is ShalatkuEvent.PrayerToggled -> togglePrayer(event.name)
            ShalatkuEvent.PrayersCleared -> clearPrayers()
            is ShalatkuEvent.DaySelected -> selectDay(event.index)
            ShalatkuEvent.TasbihIncremented -> incrementTasbih()
            ShalatkuEvent.TasbihReset -> resetTasbih()
            is ShalatkuEvent.RoundSizeSelected -> setRoundSize(event.size)
            is ShalatkuEvent.DataLoadRequested -> loadPrayers()
            ShalatkuEvent.RefreshLocationRequested -> refreshLocation()
            ShalatkuEvent.QiblaLoadRequested -> loadQibla()
            is ShalatkuEvent.MadhabSelected -> setMadhab(event.madhab)
            is ShalatkuEvent.CalculationMethodSelected -> setCalculationMethod(event.method)
            is ShalatkuEvent.AdzanNotificationsToggled -> setAdzanNotificationsEnabled(event.enabled)
        }
    }

    private fun togglePrayer(name: String) {
        val isCurrentlyDone = _uiState.value.donePrayers.contains(name)
        viewModelScope.launch {
            try {
                dao.upsert(PrayerLogEntry(prayerName = name, date = today, isDone = !isCurrentlyDone))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError("Couldn't save $name. Please try again.")
            }
        }
    }

    private fun clearPrayers() {
        viewModelScope.launch {
            try {
                dao.clearDate(today)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError("Couldn't clear today's prayers. Please try again.")
            }
        }
    }

    private fun selectDay(index: Int) {
        _uiState.update { it.copy(selectedDay = index) }
    }

    private fun incrementTasbih() {
        _uiState.update { state ->
            val next = state.tasbihCount + 1
            if (next == state.roundSize) {
                state.copy(tasbihCount = 0, completedRounds = state.completedRounds + 1)
            } else {
                state.copy(tasbihCount = next)
            }
        }
    }

    private fun resetTasbih() {
        _uiState.update { it.copy(tasbihCount = 0, completedRounds = 0) }
    }

    private fun setRoundSize(size: Int) {
        _uiState.update { it.copy(roundSize = size, tasbihCount = 0) }
        viewModelScope.launch { settingsRepository.setRoundSize(size) }
    }

    private fun setMadhab(madhab: Int) {
        viewModelScope.launch { calculationSettingsRepository.setMadhab(madhab) }
    }

    private fun setCalculationMethod(method: Int) {
        viewModelScope.launch { calculationSettingsRepository.setCalculationMethod(method) }
    }

    private fun setAdzanNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { calculationSettingsRepository.setAdzanNotificationsEnabled(enabled) }
    }

    private fun loadPrayers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val location = updateLocation()
                val prayers = fetchPrayers(location)
                _uiState.update { it.copy(prayers = prayers) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(prayers = repository.getFallbackPrayers()) }
                showError("Couldn't load the schedule. Showing a sample schedule. Check your connection and retry.")
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun refreshLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingLocation = true, errorMessage = null) }
            try {
                val location = updateLocation()
                val prayers = fetchPrayers(location)
                _uiState.update { it.copy(prayers = prayers) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError("Couldn't refresh the schedule. The times shown may be outdated.")
            } finally {
                _uiState.update { it.copy(isUpdatingLocation = false) }
            }
        }
    }

    private fun loadQibla() {
        viewModelScope.launch {
            try {
                val location = locationProvider.getLastLocation() ?: LocationProvider.FALLBACK_LOCATION
                val direction = repository.getQiblaDirection(location.first, location.second)
                _uiState.update { it.copy(qiblaDirection = direction) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError("Couldn't load the Qibla direction. Check your connection and retry.")
            }
        }
    }

    private suspend fun updateLocation(): Pair<Double, Double> {
        val detected = locationProvider.getLastLocation()
        val location = detected ?: LocationProvider.FALLBACK_LOCATION
        val name = locationProvider.getLocationName(location.first, location.second)
        val label = if (detected == null) "$name (default location)" else name
        _uiState.update { it.copy(locationCoords = location, locationName = label) }
        return location
    }

    private suspend fun fetchPrayers(location: Pair<Double, Double>) =
        repository.getPrayersFromApi(
            location.first,
            location.second,
            _uiState.value.calculationMethod,
            _uiState.value.madhab
        )

    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }
}
