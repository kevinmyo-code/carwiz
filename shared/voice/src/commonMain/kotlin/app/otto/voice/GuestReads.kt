package app.otto.voice

import app.otto.model.CarId
import app.otto.model.Vin
import kotlin.time.Instant

data class GuestScan(
    val at: Instant,
    val vin: GuestVin.LookedUp?,
    val codes: List<CarCode>?,
    val notRead: List<String>,
    val frame: StoredFrame,
    val odometerKilometres: Measured,
    val prePurchase: PrePurchaseRead? = null,
    val bmwCodes: BmwEngineCodes? = null,
)

enum class GuestChecklist { None, PrePurchase }

interface GuestReads {
    suspend fun lookUp(vin: Vin): GuestVin

    suspend fun read(checklist: GuestChecklist): GuestRead

    suspend fun movedToGuest()

    suspend fun movedToOwnCar()
}

sealed interface GuestRead {
    data class Read(val scan: GuestScan) : GuestRead

    data class OwnCar(val id: CarId, val car: String, val codes: List<CarCode>?) : GuestRead

    data class StillTrying(val stage: SetupStage) : GuestRead

    data class Stopped(val reason: SetupStop) : GuestRead
}
