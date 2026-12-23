package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlinx.datetime.LocalDate

sealed interface CleanSave {
    val tool: OttoTool

    data class Details(val newCar: Boolean, val details: CarDetails, val odometer: SaidDistance?, val skipped: Set<CriticalDetail>) : CleanSave {
        override val tool get() = OttoTool.SaveCarDetails
    }

    data class ServiceLogged(val work: ServiceWork, val done: DoneWhen, val mileage: SaidDistance?, val today: LocalDate, val details: EntryDetails = EntryDetails()) : CleanSave {
        override val tool get() = OttoTool.LogService
    }

    data class ServiceSkipped(val item: ServiceItem) : CleanSave {
        override val tool get() = OttoTool.LogService
    }
}
