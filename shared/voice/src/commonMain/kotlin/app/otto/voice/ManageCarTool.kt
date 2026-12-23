package app.otto.voice

import app.otto.model.CarId
import app.otto.model.Vin

class ManageCarTool(private val tools: CarTools, private val log: VoiceLog) {
    private sealed interface Change {
        data class Delete(val car: CarId) : Change

        data class SetVin(val car: CarId, val vin: Vin) : Change
    }

    private data class Asked(val change: Change, val turn: Int)

    private var asked: Asked? = null

    suspend fun answer(arguments: Map<String, String>, turn: Int, userSaid: String?): ToolAnswer {
        val heard = ManageCarArguments.heard(arguments) ?: return ToolAnswer.Told(ManageCarArguments.unknownAction())
        return ToolAnswer.Told(
            when (heard.action) {
                CarAction.Switch -> if (heard.car == null) ManageCarWords.notFound(ManageCarWords.WHICH_CAR, all()) else onCar(heard) { switchTo(it) }
                CarAction.Add -> named(heard.name) { add(heard.name) }
                CarAction.Rename -> onCar(heard) { rename(it, heard.name) }
                CarAction.Delete -> onCar(heard) { delete(it, turn, userSaid) }
                CarAction.SetVin -> onCar(heard) { setVin(it, heard.vin, turn, userSaid) }
                CarAction.NameFound -> if (heard.car == null) named(heard.name) { saveFoundAsNew(heard.name) } else onCar(heard) { saveFoundOn(it) }
                CarAction.NotMine -> notMine()
            },
        )
    }

    fun interrupted() {
        if (asked == null) return
        asked = null
        log.write("manage_car voided")
    }

    private suspend fun all(): List<OwnCar> = tools.ownCars.all()

    private suspend fun onCar(heard: HeardCarAction, run: suspend (OwnCar) -> String): String {
        val cars = all()
        val match = heard.car?.let { SpokenCarName.find(it, cars) } ?: cars.firstOrNull { it.id == tools.car().id }?.let(CarMatch::One)
        return when (match) {
            is CarMatch.One -> run(match.car)
            CarMatch.NoCar -> ManageCarWords.notFound(ManageCarWords.NO_SUCH_CAR, cars)
            CarMatch.Several -> ManageCarWords.notFound(ManageCarWords.SEVERAL_CARS, cars)
            null -> ManageCarWords.notFound(ManageCarWords.WHICH_CAR, cars)
        }
    }

    private suspend fun named(name: String?, except: CarId? = null, run: suspend () -> String): String =
        name?.let { said -> all().firstOrNull { it.id != except && SpokenCarName.same(it.name, said) } }?.let { ManageCarWords.nameTaken(it.name) } ?: run()

    private suspend fun switchTo(car: OwnCar): String = when (done(CarAction.Switch, tools.ownCars.pick(car.id))) {
        CarChange.Done -> ManageCarWords.switched(car.name, tools.adapter().plugIntoThisCar)
        CarChange.NoCar -> ManageCarWords.gone(car.name)
    }

    private suspend fun add(name: String?): String {
        tools.ownCars.add(name)
        done(CarAction.Add, CarChange.Done)
        return ManageCarWords.added(name)
    }

    private suspend fun rename(car: OwnCar, name: String?): String {
        if (name == null) return ManageCarWords.NO_NEW_NAME
        return named(name, except = car.id) {
            when (done(CarAction.Rename, tools.ownCars.rename(car.id, name))) {
                CarChange.Done -> ManageCarWords.renamed(car.name, name)
                CarChange.NoCar -> ManageCarWords.gone(car.name)
            }
        }
    }

    private suspend fun delete(car: OwnCar, turn: Int, userSaid: String?): String {
        if (!agreed(Change.Delete(car.id), PlainYes.DeleteCar, turn, userSaid)) return ask(CarAction.Delete, Change.Delete(car.id), turn, ManageCarWords.deleteAsk(car.name))
        val before = tools.car().id
        return when (val deleted = tools.ownCars.delete(car.id)) {
            CarDeleted.NoCar -> ManageCarWords.gone(car.name).also { done(CarAction.Delete, CarChange.NoCar) }
            is CarDeleted.Done -> {
                done(CarAction.Delete, CarChange.Done)
                ManageCarWords.deleted(car.name, deleted.leftBehind, moved = if (before == car.id) ManageCarWords.nowAbout(tools.car().name) else null)
            }
        }
    }

    private suspend fun setVin(car: OwnCar, said: String?, turn: Int, userSaid: String?): String {
        if (said == null) return ManageCarWords.NO_VIN
        val vin = when (val check = tools.ownCars.checkVin(car.id, said)) {
            is OwnVinCheck.Refused -> return ManageCarWords.vinRefused(check, car.name, said)
            is OwnVinCheck.Fits -> check.vin
        }
        val change = Change.SetVin(car.id, vin)
        if (!agreed(change, PlainYes.SetVin, turn, userSaid)) return ask(CarAction.SetVin, change, turn, ManageCarWords.vinAsk(car.name, vin))
        return when (val saved = tools.ownCars.saveVin(car.id, vin)) {
            is OwnVinCheck.Refused -> ManageCarWords.vinRefused(saved, car.name, said)
            is OwnVinCheck.Fits -> ManageCarWords.vinSaved(car.name).also { done(CarAction.SetVin, CarChange.Done) }
        }
    }

    private suspend fun saveFoundAsNew(name: String?): String = when (tools.ownCars.saveFoundAsNew(name)) {
        is FoundCar.Saved -> ManageCarWords.foundSaved(name?.let { tools.car().name }).also { done(CarAction.NameFound, CarChange.Done) }
        FoundCar.NothingWaiting, FoundCar.DoesNotFit -> ManageCarWords.foundNothing()
    }

    private suspend fun saveFoundOn(car: OwnCar): String = when (tools.ownCars.saveFoundOn(car.id)) {
        is FoundCar.Saved -> ManageCarWords.foundSaved(tools.car().name).also { done(CarAction.NameFound, CarChange.Done) }
        FoundCar.NothingWaiting -> ManageCarWords.foundNothing()
        FoundCar.DoesNotFit -> ManageCarWords.foundDoesNotFit(car.name)
    }

    private suspend fun notMine(): String {
        val scan = tools.ownCars.foundIsNotMine() ?: return if (tools.confirmInGuest()) GuestReadWords.IN_GUEST_CAR else ManageCarWords.notMineNothing()
        done(CarAction.NotMine, CarChange.Done)
        return GuestReadWords.told((tools.car() as CarSnapshot.Guest).guest, scan)
    }

    private fun agreed(change: Change, yes: PlainYes, turn: Int, userSaid: String?): Boolean =
        (asked == Asked(change, turn - 1) && yes.heard(userSaid)).also { asked = null }

    private fun ask(action: CarAction, change: Change, turn: Int, words: String): String {
        asked = Asked(change, turn)
        log.write("manage_car ${action.wire} asked")
        return words
    }

    private fun done(action: CarAction, outcome: CarChange): CarChange = outcome.also { log.write("manage_car ${action.wire} outcome=$it") }
}
