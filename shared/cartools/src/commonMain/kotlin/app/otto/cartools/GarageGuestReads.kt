package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.GuidedStep
import app.otto.garage.SavedCar
import app.otto.garage.VinDecoder
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.SinceClearedAsk
import app.otto.voice.GuestChecklist
import app.otto.voice.GuestRead
import app.otto.voice.GuestReads
import app.otto.voice.GuestScan
import app.otto.voice.GuestVin
import app.otto.voice.SetupResult
import kotlin.time.Duration

class GarageGuestReads(
    private val setup: GarageAdapterSetup,
    private val garage: () -> Garage?,
    private val units: () -> Units,
    private val readGuest: suspend (within: Duration, sinceCleared: SinceClearedAsk) -> GuidedStep,
    private val onGuest: suspend () -> Unit,
    private val onOwnCar: suspend () -> Unit,
    private val confirmed: () -> Boolean,
    private val inGuest: (vin: Vin?) -> Boolean,
    private val decoder: VinDecoder,
) : GuestReads {
    override suspend fun lookUp(vin: Vin): GuestVin =
        garage()?.carWith(vin)?.let { GuestVin.OwnCar(it.id, it.name) } ?: lookedUp(vin, decoder.decode(vin))

    override suspend fun movedToGuest() = onGuest()

    override suspend fun movedToOwnCar() = onOwnCar()

    override fun isStillIn(car: GuestScan): Boolean = inGuest(car.vin?.vin)

    override fun confirmInGuest(): Boolean = confirmed()

    override suspend fun read(checklist: GuestChecklist): GuestRead = when (val step = readGuest(READ_WITHIN, sinceClearedFor(checklist))) {
        is GuidedStep.Looked -> GuestRead.Read(guestScan(step.scan, step.decode, units()))
        is GuidedStep.OwnCar -> ownCarRead(step)
        is GuidedStep.LastInOwnCar -> GuestRead.LastInOwnCar(ownCar(step.car).name)
        else -> when (val result = setup.resultOf(step)) {
            is SetupResult.StillTrying -> GuestRead.StillTrying(result.stage)
            is SetupResult.Stopped -> GuestRead.Stopped(result.reason)
            is SetupResult.Connected, is SetupResult.NeedsName -> error("a guest read ended as $result, which only a read of the user's own car gives")
        }
    }

    private fun sinceClearedFor(checklist: GuestChecklist): SinceClearedAsk = when (checklist) {
        GuestChecklist.None -> SinceClearedAsk.Skip
        GuestChecklist.PrePurchase -> SinceClearedAsk.Read
    }

    private fun ownCarRead(step: GuidedStep.OwnCar): GuestRead.OwnCar {
        val car = ownCar(step.car)
        return GuestRead.OwnCar(car.id, car.name, step.codes?.map { carCode(it.code, car.details.make) })
    }

    private fun ownCar(id: CarId): SavedCar = checkNotNull(garage()?.car(id)) { "a guest read found the adapter in a car that is not in the garage" }
}
