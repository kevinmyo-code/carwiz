package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class CallCarTools(
    private val garage: CarTools,
    private val guestReads: GuestReads,
    private val zone: () -> TimeZone,
    private val now: () -> Instant = Clock.System::now,
    start: CallCar = CallCar.Garage,
    private val choice: CarChoice = HeldCarChoice(start.pick),
) : CarTools {
    private val startedOn: String? = garage.car().name
    private val startedOnId: CarId? = garage.car().id
    private var lastGuest: GuestCar? = (start as? CallCar.Guest)?.car
    private val chosen: CallCar
        get() = when (choice.current()) {
            CarPick.OwnCar -> CallCar.Garage
            CarPick.AnotherCar -> CallCar.Guest(lastGuest ?: GuestCar.NoDetails)
        }
    private var guestNumber = if (start is CallCar.Guest) 1 else 0
    private val ownCarsVisited = setOfNotNull(startedOnId).toMutableSet()

    fun recorded(): String? = lastGuest?.let { guest -> guest.spoken?.let { "$it (guest car)" } ?: "a guest car" } ?: startedOn ?: garage.car().name

    fun carToRemember(): PastCallCar {
        if (lastGuest != null) return PastCallCar.Guest
        val ended = garage.car().id
        val visited = ownCarsVisited + setOfNotNull(ended)
        return when {
            visited.isEmpty() -> PastCallCar.NoCar
            ended != null && visited.size == 1 -> PastCallCar.Own(ended)
            else -> PastCallCar.Changed
        }
    }

    override fun car(): CarSnapshot = carOf(chosen)

    override fun cardOwner(): CardOwner = ownerOf(chosen)

    override fun onCall(): CarOnCall = when (val car = chosen) {
        CallCar.Garage -> garage.onCall()
        is CallCar.Guest -> CarOnCall(carOf(car), ownerOf(car))
    }

    private fun carOf(car: CallCar): CarSnapshot = when (car) {
        CallCar.Garage -> garage.car()
        is CallCar.Guest -> CarSnapshot.Guest(car.car)
    }

    private fun ownerOf(car: CallCar): CardOwner = when (car) {
        CallCar.Garage -> garage.cardOwner()
        is CallCar.Guest -> CardOwner.Guest(guestNumber)
    }

    override fun leakMap(car: CarDetails): LeakMap? = garage.leakMap(car)

    override val fluidLeaks: FluidLeakBook get() = garage.fluidLeaks

    override val ownCars: OwnCars = CallOwnCars(garage.ownCars, { !onGarageCar }, ::nowOnOwnCar, ::nowOnFoundGuest)

    override fun adapter(): AdapterSeen = garage.adapter()

    override fun units(): Units = garage.units()

    val onGarageCar: Boolean get() = chosen == CallCar.Garage

    override fun live(): LiveWindow = garage.live().let { live ->
        val guest = (chosen as? CallCar.Guest)?.car
        if (guest != null && guest.scan == null) LiveWindow(live.at, LiveState.Guest, emptyList()) else live
    }

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer {
        val guest = (chosen as? CallCar.Guest)?.car
        return when (val route = OttoTool.onCar(call)) {
            is ToolRoute.Switch -> when (route.to) {
                CarSwitch.AnotherCar -> ToolAnswer.Told(switchToGuest(call.arguments, guest))
                CarSwitch.GarageCar -> ToolAnswer.Told(switchToGarage())
            }
            is ToolRoute.Task -> if (guest == null) garage.run(call, issues) else forGuest(route.task, call, guest, issues)
        }
    }

    override suspend fun quickCheckOffered() {
        if (chosen == CallCar.Garage) garage.quickCheckOffered()
    }

    override fun setupDue(trigger: SetupTrigger): Boolean = chosen == CallCar.Garage && garage.setupDue(trigger)

    override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = if (chosen == CallCar.Garage) garage.setupOwed(trigger) else null

    override suspend fun clearCheck(): ClearStart = clearStop()?.let(ClearStart::Stopped) ?: garage.clearCheck()

    override suspend fun clearCodes(): ClearOutcome = clearStop()?.let(ClearOutcome::Stopped) ?: garage.clearCodes()

    override suspend fun deleteService(target: NumberedEntry): LogChange = if (chosen == CallCar.Garage) garage.deleteService(target) else LogChange.NoCar

    override suspend fun setInterval(item: ServiceItem, interval: ServiceInterval): Logged = if (chosen == CallCar.Garage) garage.setInterval(item, interval) else Logged.NoCar

    private fun clearStop(): ClearStop? = if (chosen == CallCar.Garage) null else ClearStop.GuestCar

    private suspend fun switchToGuest(arguments: Map<String, String>, before: GuestCar?): String =
        when (val heard = GuestCarArguments.heard(arguments, before, now(), zone())) {
            is HeardGuest.UnknownReason -> GuestCarArguments.unknownReason(heard.said)
            is HeardGuest.Car -> {
                if (chosen == CallCar.Garage) guestReads.movedToGuest()
                if (!heard.sameCar) guestNumber++
                lastGuest = heard.guest
                choice.choose(CarPick.AnotherCar)
                "This call is now about the guest car, ${heard.guest.spoken ?: "with no make, model, or year yet"}, ${heard.guest.reason.said}. " +
                    (if (heard.guest.scan == null) "It is not in the garage, it has no scans, and nothing about it is saved." else "It is not in the garage, and nothing about it is saved.") +
                    heard.notUnderstood.takeIf { it.isNotEmpty() }?.let { " Not understood: ${it.joinToString("; ")}." }.orEmpty() +
                    firstWords(heard.guest)
            }
        }

    private fun firstWords(guest: GuestCar): String =
        if (guest.scan == null && guest.reason.checklist == GuestChecklist.PrePurchase) " $CHECK_IT_OVER" else ""

    private suspend fun switchToGarage(): String {
        nowOnOwnCar(leavesGuest = !onGarageCar)
        val back = garage.car().name?.let { "This call is about the user's own car again: $it." }
            ?: "This call is about the user's own car again, but no car is in the app yet."
        return listOfNotNull(back, garage.adapter().plugIntoThisCar).joinToString(" ")
    }

    private suspend fun nowOnOwnCar(leavesGuest: Boolean) {
        if (leavesGuest) guestReads.movedToOwnCar()
        choice.choose(CarPick.OwnCar)
        garage.car().id?.let(ownCarsVisited::add)
    }

    private suspend fun nowOnFoundGuest(scan: GuestScan, sameGuest: Boolean) {
        val guest = lastGuest?.takeIf { sameGuest }
        nowOnGuestRead(guest ?: GuestCar.NoDetails, scan, newGuest = guest?.scan != null || !sameGuest)
    }

    private suspend fun nowOnGuestRead(guest: GuestCar, scan: GuestScan, newGuest: Boolean) {
        if (newGuest) guestNumber++
        guestReads.movedToGuest()
        lastGuest = guest.scanned(scan)
        choice.choose(CarPick.AnotherCar)
    }

    private suspend fun forGuest(tool: CarTask, call: ModelEvent.ToolCall, guest: GuestCar, issues: KnownIssues): ToolAnswer = when (tool) {
        CarTask.LookUpKnownIssues -> ToolAnswer.Told(issues.report(CarSnapshot.Guest(guest), zone()))
        CarTask.SaveCarDetails, CarTask.LogService, CarTask.EditService, CarTask.LinkFix -> ToolAnswer.Told(NOT_SAVED)
        CarTask.ConnectAdapter -> ToolAnswer.Told(read(guest))
        CarTask.ReadFreezeFrame -> guest.scan?.let { FreezeFrameReport.answer(it.frame) } ?: ToolAnswer.Told(NOT_READ)
        CarTask.SummarizeLiveData, CarTask.ReadMonitorTests, CarTask.CodePlaybook -> if (guest.scan == null) ToolAnswer.Told(NOT_READ) else garage.run(call, issues)
        CarTask.FindObdPort -> ToolAnswer.Told(NO_PORT_TABLE)
        CarTask.RepairGuide -> ToolAnswer.Told(NO_GUIDES_FOR_GUEST)
        CarTask.ReadDriveHistory -> ToolAnswer.Told(NO_HISTORY_FOR_GUEST)
        CarTask.CheckFluidLeak -> ToolAnswer.Told(FluidLeakReport.of(CarSnapshot.Guest(guest), fluidLeaks, call.arguments[OttoTool.FLUID_ARGUMENT]))
    }

    private suspend fun read(guest: GuestCar): String = when (val read = guestReads.read(guest.reason.checklist)) {
        is GuestRead.Read -> {
            nowOnGuestRead(guest, read.scan, newGuest = guest.scan != null)
            GuestReadWords.told(car(), read.scan)
        }
        is GuestRead.OwnCar ->
            "This is the user's own ${read.car}; offer to switch with ${OttoTool.UseGarageCar.toolName}. Its VIN matches, so the read is " +
                "saved on the ${read.car} as usual. ${SetupReport.codeWords(read.codes)}"
        is GuestRead.StillTrying -> SetupReport.of(SetupResult.StillTrying(read.stage))
        is GuestRead.Stopped -> SetupReport.guestStopped(read.reason)
    }

    companion object {
        val CHECK_IT_OVER =
            "If the adapter is plugged into this car, say you will read the codes, whether they were cleared recently, and the mileage, " +
                "then call ${OttoTool.ConnectAdapter.toolName}."

        val NOT_SAVED =
            "Not saved: this call is about a guest car, and the app keeps nothing about it. To note its make, model, or year " +
                "for this call, call ${OttoTool.UseAnotherCar.toolName} again."

        val NOT_READ =
            "Not read yet: the adapter has not read this guest car in this call. If the adapter is plugged into this car with the " +
                "ignition on, call ${OttoTool.ConnectAdapter.toolName} first. Otherwise help from what the user describes."

        const val NO_PORT_TABLE =
            "Not available: the port table looks up only the user's own car for now. Say the port is usually under the dashboard " +
                "on the driver's side, and help the user find it there."

        const val NO_HISTORY_FOR_GUEST =
            "No drive history: this call is about a guest car, and the app records drives only of the user's own cars. Help from the codes and what the user describes."

        const val NO_GUIDES_FOR_GUEST = "Not available: the repair guides look up only the user's own car for now. ${RepairGuideReport.GENERAL_ONLY}"
    }
}
