package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.DecodeWarning
import app.otto.model.Vin

class FakeGuestReads(var next: GuestRead) : GuestReads {
    var answers: suspend (Vin) -> GuestVin = { error("this test looks up no VIN") }
    var onRead: suspend () -> GuestRead = { next }
    val lookedUp = mutableListOf<Vin>()
    var reads = 0
        private set
    val checklists = mutableListOf<GuestChecklist>()
    val moves = mutableListOf<String>()
    var ownCarInDoubt: String? = null
    var stillIn = true

    override suspend fun lookUp(vin: Vin): GuestVin {
        lookedUp += vin
        return answers(vin)
    }

    override suspend fun read(checklist: GuestChecklist): GuestRead {
        reads++
        checklists += checklist
        return ownCarInDoubt?.let(GuestRead::LastInOwnCar) ?: onRead()
    }

    override fun isStillIn(car: GuestScan) = stillIn

    override fun confirmInGuest(): Boolean = (ownCarInDoubt != null).also { ownCarInDoubt = null }

    override suspend fun movedToGuest() {
        moves += "guest"
    }

    override suspend fun movedToOwnCar() {
        moves += "own car"
    }
}

fun lookedUp(details: CarDetails, warnings: Set<DecodeWarning> = emptySet(), vin: Vin = carsOwnVin) =
    GuestVin.LookedUp(vin, VinLookup.Decoded(details, warnings))

val carsOwnVin = Vin.parse("4T1BF1FK0HU000001")!!

val noGuestReads = object : GuestReads {
    override suspend fun lookUp(vin: Vin): GuestVin = error("this test looks up no VIN")

    override suspend fun read(checklist: GuestChecklist): GuestRead = error("this test reads no guest car")

    override fun isStillIn(car: GuestScan) = false

    override fun confirmInGuest() = false

    override suspend fun movedToGuest() = Unit

    override suspend fun movedToOwnCar() = Unit
}
