package app.otto.voice

import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class CallCarTools(
    private val garage: CarTools,
    private val zone: () -> TimeZone,
    private val now: () -> Instant = Clock.System::now,
) : CarTools {
    private var chosen: CallCar = CallCar.Garage
    private val startedOn: String? = garage.car().name
    private var lastGuest: GuestCar? = null

    fun recorded(): String? = lastGuest?.let { guest -> guest.spoken?.let { "$it (guest car)" } ?: "a guest car" } ?: startedOn

    override fun car(): CarSnapshot = when (val car = chosen) {
        CallCar.Garage -> garage.car()
        is CallCar.Guest -> CarSnapshot.Guest(car.car)
    }

    override fun adapter(): AdapterSeen = garage.adapter()

    override fun live(): LiveWindow = garage.live().let { live ->
        if (chosen is CallCar.Guest) LiveWindow(live.at, LiveState.Guest, emptyList()) else live
    }

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer {
        val tool = OttoTool.entries.firstOrNull { it.toolName == call.name } ?: error("no tool is named ${call.name}")
        val guest = (chosen as? CallCar.Guest)?.car
        return when (tool) {
            OttoTool.UseAnotherCar -> ToolAnswer.Told(switchToGuest(call.arguments, guest))
            OttoTool.UseGarageCar -> ToolAnswer.Told(switchToGarage())
            else -> if (guest == null) garage.run(call, issues) else ToolAnswer.Told(forGuest(tool, guest, issues))
        }
    }

    override suspend fun quickCheckOffered() {
        if (chosen == CallCar.Garage) garage.quickCheckOffered()
    }

    override fun setupDue(trigger: SetupTrigger): Boolean = chosen == CallCar.Garage && garage.setupDue(trigger)

    override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = if (chosen == CallCar.Garage) garage.setupOwed(trigger) else null

    private fun switchToGuest(arguments: Map<String, String>, before: GuestCar?): String =
        when (val heard = GuestCarArguments.heard(arguments, before, now(), zone())) {
            is HeardGuest.UnknownReason -> GuestCarArguments.unknownReason(heard.said)
            is HeardGuest.Car -> {
                chosen = CallCar.Guest(heard.guest)
                lastGuest = heard.guest
                "This call is now about the guest car, ${heard.guest.spoken ?: "with no make, model, or year yet"}, ${heard.guest.reason.said}. " +
                    "It is not in the garage, it has no scans, and nothing about it is saved." +
                    heard.notUnderstood.takeIf { it.isNotEmpty() }?.let { " Not understood: ${it.joinToString("; ")}." }.orEmpty()
            }
        }

    private fun switchToGarage(): String {
        chosen = CallCar.Garage
        return garage.car().name?.let { "This call is about the user's own car again: $it." }
            ?: "This call is about the user's own car again, but no car is in the app yet."
    }

    private suspend fun forGuest(tool: OttoTool, guest: GuestCar, issues: KnownIssues): String = when (tool) {
        OttoTool.LookUpKnownIssues -> issues.report(CarSnapshot.Guest(guest), zone())
        OttoTool.SaveCarDetails, OttoTool.LogService -> NOT_SAVED
        OttoTool.SummarizeLiveData, OttoTool.ReadFreezeFrame, OttoTool.ReadMonitorTests, OttoTool.ConnectAdapter, OttoTool.FindObdPort -> NOT_READ
        OttoTool.Consult, OttoTool.SendFeedback, OttoTool.UseAnotherCar, OttoTool.UseGarageCar -> error("${tool.toolName} never reaches the guest car's tools")
    }

    companion object {
        val NOT_SAVED =
            "Not saved: this call is about a guest car, and the app keeps nothing about it. To note its make, model, or year " +
                "for this call, call ${OttoTool.UseAnotherCar.toolName} again."

        const val NOT_READ =
            "Not available: this call is about a guest car, and the adapter works only with the user's own car for now. Say you " +
                "cannot read this car yet, and help from what the user describes."
    }
}
