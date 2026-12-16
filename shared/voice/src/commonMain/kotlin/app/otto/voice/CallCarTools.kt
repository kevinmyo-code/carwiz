package app.otto.voice

import app.otto.model.CarId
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
    private var adapterAfterGuest = AdapterAfterGuest.Free
    private var guestNumber = if (start is CallCar.Guest) 1 else 0

    fun recorded(): String? = lastGuest?.let { guest -> guest.spoken?.let { "$it (guest car)" } ?: "a guest car" } ?: startedOn

    fun carToRemember(): PastCallCar {
        if (lastGuest != null) return PastCallCar.Guest
        val ended = garage.car().id
        return when {
            ended != startedOnId -> PastCallCar.Changed
            ended == null -> PastCallCar.NoCar
            else -> PastCallCar.Own(ended)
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

    override fun adapter(): AdapterSeen = garage.adapter()

    override fun units(): Units = garage.units()

    val onGarageCar: Boolean get() = chosen == CallCar.Garage

    override fun live(): LiveWindow = garage.live().let { live ->
        val car = chosen
        when {
            car is CallCar.Guest && car.car.scan == null -> LiveWindow(live.at, LiveState.Guest, emptyList())
            car == CallCar.Garage && adapterAfterGuest == AdapterAfterGuest.InTheGuestCar -> LiveWindow(live.at, LiveState.InAnotherCar, emptyList())
            else -> live
        }
    }

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer {
        val tool = OttoTool.entries.firstOrNull { it.toolName == call.name } ?: error("no tool is named ${call.name}")
        val guest = (chosen as? CallCar.Guest)?.car
        return when (tool) {
            OttoTool.UseAnotherCar -> ToolAnswer.Told(switchToGuest(call.arguments, guest))
            OttoTool.UseGarageCar -> ToolAnswer.Told(switchToGarage())
            else -> if (guest == null) forGarageCar(tool, call, issues) else forGuest(tool, call, guest, issues)
        }
    }

    override suspend fun quickCheckOffered() {
        if (chosen == CallCar.Garage) garage.quickCheckOffered()
    }

    override fun setupDue(trigger: SetupTrigger): Boolean = chosen == CallCar.Garage && garage.setupDue(trigger)

    override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = if (chosen == CallCar.Garage) garage.setupOwed(trigger) else null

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
        if (chosen != CallCar.Garage) adapterAfterGuest = guestReads.movedToOwnCar()
        choice.choose(CarPick.OwnCar)
        val back = garage.car().name?.let { "This call is about the user's own car again: $it." }
            ?: "This call is about the user's own car again, but no car is in the app yet."
        return if (adapterAfterGuest == AdapterAfterGuest.InTheGuestCar) "$back $STILL_IN_GUEST_CAR" else back
    }

    private suspend fun forGarageCar(tool: OttoTool, call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer {
        if (tool == OttoTool.ConnectAdapter) adapterAfterGuest = AdapterAfterGuest.Free
        val readsTheGuestCar = adapterAfterGuest == AdapterAfterGuest.InTheGuestCar && tool in READ_FROM_THE_ADAPTER
        return if (readsTheGuestCar) ToolAnswer.Told(ADAPTER_IN_GUEST_CAR) else garage.run(call, issues)
    }

    private suspend fun forGuest(tool: OttoTool, call: ModelEvent.ToolCall, guest: GuestCar, issues: KnownIssues): ToolAnswer = when (tool) {
        OttoTool.LookUpKnownIssues -> ToolAnswer.Told(issues.report(CarSnapshot.Guest(guest), zone()))
        OttoTool.SaveCarDetails, OttoTool.LogService -> ToolAnswer.Told(NOT_SAVED)
        OttoTool.ConnectAdapter -> ToolAnswer.Told(read(guest))
        OttoTool.ReadFreezeFrame -> ToolAnswer.Told(guest.scan?.let { FreezeFrameReport.of(it.frame) } ?: NOT_READ)
        OttoTool.SummarizeLiveData, OttoTool.ReadMonitorTests -> if (guest.scan == null) ToolAnswer.Told(NOT_READ) else garage.run(call, issues)
        OttoTool.FindObdPort -> ToolAnswer.Told(NO_PORT_TABLE)
        OttoTool.Consult, OttoTool.SendFeedback, OttoTool.WatchDrive, OttoTool.UseAnotherCar, OttoTool.UseGarageCar -> error("${tool.toolName} never reaches the guest car's tools")
    }

    private suspend fun read(guest: GuestCar): String = when (val read = guestReads.read(guest.reason.checklist)) {
        is GuestRead.Read -> {
            val scanned = guest.scanned(read.scan)
            if (guest.scan != null) guestNumber++
            guestReads.movedToGuest()
            lastGuest = scanned
            choice.choose(CarPick.AnotherCar)
            "The adapter read the guest car${scanned.spoken?.let { ", $it" }.orEmpty()}, and nothing from the read is saved. " +
                SetupReport.codeWords(read.scan.codes) + " The car facts now hold this read."
        }
        is GuestRead.OwnCar ->
            "This is the user's own ${read.car}; offer to switch with ${OttoTool.UseGarageCar.toolName}. Its VIN matches, so the read is " +
                "saved on the ${read.car} as usual. ${SetupReport.codeWords(read.codes)}"
        is GuestRead.StillTrying -> SetupReport.of(SetupResult.StillTrying(read.stage))
        is GuestRead.Stopped -> SetupReport.guestStopped(read.reason)
    }

    companion object {
        private val READ_FROM_THE_ADAPTER = setOf(OttoTool.SummarizeLiveData, OttoTool.ReadMonitorTests)

        val CHECK_IT_OVER =
            "If the adapter is plugged into this car, say you will read the codes, whether they were cleared recently, and the mileage, " +
                "then call ${OttoTool.ConnectAdapter.toolName}."

        private const val STILL_IN_GUEST_CAR =
            "The adapter is still plugged into the guest car, so it does not read this car. Say so, and ask the user to plug it into their own car before you read anything from it."

        val NOT_SAVED =
            "Not saved: this call is about a guest car, and the app keeps nothing about it. To note its make, model, or year " +
                "for this call, call ${OttoTool.UseAnotherCar.toolName} again."

        val NOT_READ =
            "Not read yet: the adapter has not read this guest car in this call. If the adapter is plugged into this car with the " +
                "ignition on, call ${OttoTool.ConnectAdapter.toolName} first. Otherwise help from what the user describes."

        val ADAPTER_IN_GUEST_CAR =
            "Not read: the adapter is still plugged into the guest car, so it would read that car, not the user's. Ask the user to " +
                "plug it into their own car with the ignition on, then call ${OttoTool.ConnectAdapter.toolName}."

        const val NO_PORT_TABLE =
            "Not available: the port table looks up only the user's own car for now. Say the port is usually under the dashboard " +
                "on the driver's side, and help the user find it there."
    }
}
