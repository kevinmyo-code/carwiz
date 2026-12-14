package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import app.otto.model.ServiceItem

sealed interface CleanSave {
    val tool: OttoTool

    data class Details(val newCar: Boolean, val details: CarDetails, val odometer: SaidDistance?, val skipped: Set<CriticalDetail>) : CleanSave {
        override val tool get() = OttoTool.SaveCarDetails
    }

    data class ServiceLogged(val item: ServiceItem, val done: DoneWhen, val mileage: SaidDistance?) : CleanSave {
        override val tool get() = OttoTool.LogService
    }

    data class ServiceSkipped(val item: ServiceItem) : CleanSave {
        override val tool get() = OttoTool.LogService
    }
}
