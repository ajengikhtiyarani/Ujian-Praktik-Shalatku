package com.example.shalatku

import com.example.shalatku.data.LocationSource
import com.example.shalatku.data.PrayerCalculationSettingsRepository
import com.example.shalatku.data.PrayerLogDao
import com.example.shalatku.data.PrayerLogEntry
import com.example.shalatku.data.RoundSizeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakePrayerLogDao : PrayerLogDao {
    private val entriesByDate = MutableStateFlow<Map<String, List<PrayerLogEntry>>>(emptyMap())
    override suspend fun upsert(entry: PrayerLogEntry) {
        entriesByDate.update(entry.date) { current ->
            current.filterNot { it.prayerName == entry.prayerName } + entry
        }
    }

    override fun observeByDate(date: String): Flow<List<PrayerLogEntry>> =
        entriesByDate.asStateFlow().map { it[date] ?: emptyList() }

    override fun observeByDates(dates: List<String>): Flow<List<PrayerLogEntry>> =
        entriesByDate.asStateFlow().map { map -> dates.flatMap { map[it] ?: emptyList() } }

    override suspend fun clearDate(date: String) {
        entriesByDate.update(date) { emptyList() }
    }

    private fun MutableStateFlow<Map<String, List<PrayerLogEntry>>>.update(
        date: String,
        transform: (List<PrayerLogEntry>) -> List<PrayerLogEntry>
    ) {
        value = value.toMutableMap().apply { put(date, transform(get(date) ?: emptyList())) }
    }
}

private class FakeRoundSizeRepository : RoundSizeRepository {
    private val _roundSize = MutableStateFlow(33)
    override val roundSize: Flow<Int> = _roundSize.asStateFlow()
    override suspend fun setRoundSize(size: Int) {
        _roundSize.value = size
    }
}

private class FakeLocationSource(
    var location: Pair<Double, Double>? = -7.7956 to 110.3695
) : LocationSource {
    override suspend fun getLastLocation(): Pair<Double, Double>? = location

    override suspend fun getLocationName(lat: Double, lon: Double): String = "Test Location"
}

private class FakePrayerCalculationSettingsRepository : PrayerCalculationSettingsRepository {
    private val _madhab = MutableStateFlow(0)
    private val _calculationMethod = MutableStateFlow(2)
    private val _adzanNotificationsEnabled = MutableStateFlow(false)
    override val madhab: Flow<Int> = _madhab.asStateFlow()
    override val calculationMethod: Flow<Int> = _calculationMethod.asStateFlow()
    override val adzanNotificationsEnabled: Flow<Boolean> = _adzanNotificationsEnabled.asStateFlow()
    override suspend fun setMadhab(madhab: Int) { _madhab.value = madhab }
    override suspend fun setCalculationMethod(method: Int) { _calculationMethod.value = method }
    override suspend fun setAdzanNotificationsEnabled(enabled: Boolean) { _adzanNotificationsEnabled.value = enabled }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ShalatkuViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel() =
        ShalatkuViewModel(
            FakePrayerLogDao(),
            FakeRoundSizeRepository(),
            FakePrayerCalculationSettingsRepository(),
            FakeLocationSource()
        )

    private fun ShalatkuViewModel.tap(times: Int) =
        repeat(times) { onEvent(ShalatkuEvent.TasbihIncremented) }

    private val ShalatkuViewModel.state: ShalatkuUiState get() = uiState.value

    @Test
    fun startsEmpty() = runTest {
        val vm = newViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
        assertEquals(33, vm.state.roundSize)
        assertTrue(vm.state.donePrayers.isEmpty())
        assertEquals(0, vm.state.doneCount)
        assertEquals(0, vm.state.selectedDay)
    }

    @Test
    fun incrementTasbihCountsUp() = runTest {
        val vm = newViewModel()
        vm.tap(12)
        assertEquals(12, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
    }

    @Test
    fun roundIsNotCompleteAt32Taps() = runTest {
        val vm = newViewModel()
        vm.tap(32)
        assertEquals(32, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
    }
    @Test
    fun the33rdTapCompletesARoundAndStartsANewOne() = runTest {
        val vm = newViewModel()
        vm.tap(33)
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(1, vm.state.completedRounds)
    }
    @Test
    fun countContinuesInTheNewRound() = runTest {
        val vm = newViewModel()
        vm.tap(33 + 5)
        assertEquals(5, vm.state.tasbihCount)
        assertEquals(1, vm.state.completedRounds)
    }
    @Test
    fun roundsAccumulate() = runTest {
        val vm = newViewModel()
        vm.tap(33 * 3 + 1)
        assertEquals(1, vm.state.tasbihCount)
        assertEquals(3, vm.state.completedRounds)
    }
    @Test
    fun resetTasbihClearsCountAndRounds() = runTest {
        val vm = newViewModel()
        vm.tap(40)
        vm.onEvent(ShalatkuEvent.TasbihReset)
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
    }
    @Test
    fun resetTasbihLeavesPrayersAndDayAlone() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        vm.onEvent(ShalatkuEvent.DaySelected(3))
        vm.tap(5)
        vm.onEvent(ShalatkuEvent.TasbihReset)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("Subuh"), vm.state.donePrayers)
        assertEquals(3, vm.state.selectedDay)
    }
    @Test
    fun togglePrayerTicksThenUnticks() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("Subuh"), vm.state.donePrayers)
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.state.donePrayers.isEmpty())
    }
    @Test
    fun togglePrayerKeepsTickOrderAndNeverDuplicates() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Dzuhur"))
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Isya"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf("Dzuhur", "Subuh", "Isya"), vm.state.donePrayers.toSet())
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf("Dzuhur", "Isya"), vm.state.donePrayers.toSet())
    }

    @Test
    fun selectDayStoresTheIndex() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.DaySelected(4))
        assertEquals(4, vm.state.selectedDay)
        vm.onEvent(ShalatkuEvent.DaySelected(0))
        assertEquals(0, vm.state.selectedDay)
    }
    @Test
    fun separateInstancesDoNotShareState() = runTest {
        val a = newViewModel()
        val b = newViewModel()
        a.tap(7)
        a.onEvent(ShalatkuEvent.PrayerToggled("Ashar"))
        a.onEvent(ShalatkuEvent.DaySelected(2))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotSame(a, b)
        assertEquals(0, b.state.tasbihCount)
        assertTrue(b.state.donePrayers.isEmpty())
        assertEquals(0, b.state.selectedDay)
    }
    @Test
    fun clearPrayersEmptiesTheListAndLeavesTheRestAlone() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        vm.onEvent(ShalatkuEvent.PrayerToggled("Isya"))
        vm.onEvent(ShalatkuEvent.DaySelected(2))
        vm.tap(4)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onEvent(ShalatkuEvent.PrayersCleared)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.state.donePrayers.isEmpty())
        assertEquals(2, vm.state.selectedDay)
        assertEquals(4, vm.state.tasbihCount)
    }
    @Test
    fun setRoundSizeResetsCountButKeepsCompletedRounds() = runTest {
        val vm = newViewModel()
        vm.tap(33 + 10)
        vm.onEvent(ShalatkuEvent.RoundSizeSelected(99))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(99, vm.state.roundSize)
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(1, vm.state.completedRounds)
    }
    @Test
    fun aRoundEndsAtTheChosenRoundSize() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.RoundSizeSelected(100))
        testDispatcher.scheduler.advanceUntilIdle()
        vm.tap(99)
        assertEquals(99, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
        vm.tap(1)
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(1, vm.state.completedRounds)
    }
    @Test
    fun doneCountFollowsDonePrayers() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        vm.onEvent(ShalatkuEvent.PrayerToggled("Dzuhur"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, vm.state.doneCount)
        vm.onEvent(ShalatkuEvent.PrayersCleared)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, vm.state.doneCount)
    }
    @Test
    fun donePrayersSurvivesACrossNewViewModelInstanceBackedByTheSameFakeDao() = runTest {
        val dao = FakePrayerLogDao()
        val vm1 = ShalatkuViewModel(
            dao, FakeRoundSizeRepository(), FakePrayerCalculationSettingsRepository(), FakeLocationSource()
        )
        vm1.onEvent(ShalatkuEvent.PrayerToggled("Maghrib"))
        testDispatcher.scheduler.advanceUntilIdle()
        val vm2 = ShalatkuViewModel(
            dao, FakeRoundSizeRepository(), FakePrayerCalculationSettingsRepository(), FakeLocationSource()
        )
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("Maghrib"), vm2.state.donePrayers)
    }
    @Test
    fun roundSizeSurvivesAcrossNewViewModelInstanceBackedByTheSameFakeSettingsRepository() = runTest {
        val settings = FakeRoundSizeRepository()
        val vm1 = ShalatkuViewModel(
            FakePrayerLogDao(), settings, FakePrayerCalculationSettingsRepository(), FakeLocationSource()
        )
        vm1.onEvent(ShalatkuEvent.RoundSizeSelected(99))
        testDispatcher.scheduler.advanceUntilIdle()

        val vm2 = ShalatkuViewModel(
            FakePrayerLogDao(), settings, FakePrayerCalculationSettingsRepository(), FakeLocationSource()
        )
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(99, vm2.state.roundSize)
    }
}
