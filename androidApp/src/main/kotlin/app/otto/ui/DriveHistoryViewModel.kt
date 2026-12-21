package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.garage.DriveBook
import app.otto.garage.DriveHistoryPage
import app.otto.garage.DriveTrend
import app.otto.garage.SavedCar
import app.otto.garage.trend
import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

class DriveHistoryViewModel(private val book: DriveBook) : ViewModel() {
    fun open(car: CarId, picked: LocalDate?): DriveHistoryPage = DriveHistoryPage(book, car, TimeZone::currentSystemDefault, viewModelScope, picked)

    suspend fun trend(car: SavedCar, code: DtcCode, reading: LivePid): DriveTrend? {
        val zone = TimeZone.currentSystemDefault()
        return book.trend(car, code, reading, Clock.System.todayIn(zone), zone)
    }
}
