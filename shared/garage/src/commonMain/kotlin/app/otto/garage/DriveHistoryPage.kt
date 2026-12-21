package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.LivePid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

sealed interface DriveHistory {
    data object Loading : DriveHistory

    data object NoDrives : DriveHistory

    data class Shown(val days: Set<LocalDate>, val day: DriveDay, val reading: LivePid?) : DriveHistory {
        val chart: DriveChart? get() = reading?.let { DriveChart(day, it) }
    }
}

class DriveHistoryPage(private val book: DriveBook, val car: CarId, private val zone: () -> TimeZone, private val scope: CoroutineScope, picked: LocalDate? = null) {
    private val current = MutableStateFlow<DriveHistory>(DriveHistory.Loading)
    private var loading: Job? = null

    val state: StateFlow<DriveHistory> = current.asStateFlow()

    init {
        load(picked)
    }

    fun pick(date: LocalDate) {
        if ((current.value as? DriveHistory.Shown)?.days?.contains(date) != true) return
        load(date)
    }

    fun pick(reading: LivePid) {
        current.update { shown -> if (shown is DriveHistory.Shown && reading in shown.day.readings) shown.copy(reading = reading) else shown }
    }

    private fun load(picked: LocalDate?) {
        val reading = (current.value as? DriveHistory.Shown)?.reading
        loading?.cancel()
        loading = scope.launch {
            val zone = zone()
            val days = book.daysWithDrives(car, zone)
            val date = picked?.takeIf { it in days } ?: days.maxOrNull() ?: return@launch run { current.value = DriveHistory.NoDrives }
            val day = book.day(car, date, zone)
            current.value = DriveHistory.Shown(days, day, reading?.takeIf { it in day.readings } ?: day.readings.firstOrNull())
        }
    }
}
