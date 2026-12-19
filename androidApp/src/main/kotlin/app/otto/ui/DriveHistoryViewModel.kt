package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.garage.DriveBook
import app.otto.garage.DriveHistoryPage
import app.otto.model.CarId
import kotlinx.datetime.TimeZone

class DriveHistoryViewModel(private val book: DriveBook) : ViewModel() {
    fun open(car: CarId): DriveHistoryPage = DriveHistoryPage(book, car, TimeZone::currentSystemDefault, viewModelScope)
}
