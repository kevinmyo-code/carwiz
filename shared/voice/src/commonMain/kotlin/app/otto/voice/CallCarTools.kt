package app.otto.voice

import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone

class CallCarTools(
    private val garage: CarTools,
    start: CallCar,
    private val zone: () -> TimeZone,
    private val now: () -> Instant = Clock.System::now,
) : CarTools {
    private val chosen = MutableStateFlow(start)

    val callCar: StateFlow<CallCar> = chosen.asStateFlow()

    fun useAnotherCar() {
        if (chosen.value == CallCar.Garage) chosen.value = CallCar.Guest(GuestCar.Unknown)
    }

    override fun car(): CarSnapshot = when (val car = chosen.value) {
        CallCar.Garage -> garage.car()
        is CallCar.Guest -> CarSnapshot.Guest(car.car)
    }

    override fun adapter(): AdapterSeen = garage.adapter()

    override fun live(): LiveWindow = garage.live().let { live ->
        if (chosen.value is CallCar.Guest) LiveWindow(live.at, LiveState.Guest, emptyList()) else live
    }

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer {
        val tool = OttoTool.entries.firstOrNull { it.toolName == call.name } ?: error("no tool is named ${call.name}")
        val guest = (chosen.value as? CallCar.Guest)?.car
        return when (tool) {
            OttoTool.UseAnotherCar -> ToolAnswer.Told(switchToGuest(call.arguments, guest))
            OttoTool.UseGarageCar -> ToolAnswer.Told(switchToGarage())
            else -> if (guest == null) garage.run(call, issues) else ToolAnswer.Told(forGuest(tool, guest, issues))
        }
    }

    override suspend fun quickCheckOffered() = garage.quickCheckOffered()

    override fun setupDue(trigger: SetupTrigger): Boolean = chosen.value == CallCar.Garage && garage.setupDue(trigger)

    override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = if (chosen.value == CallCar.Garage) garage.setupOwed(trigger) else null

    private fun switchToGuest(arguments: Map<String, String>, before: GuestCar?): String =
        when (val heard = GuestCarArguments.heard(arguments, before, now(), zone())) {
            is HeardGuest.NoReason -> GuestCarArguments.noReason(heard.said)
            is HeardGuest.Car -> {
                chosen.value = CallCar.Guest(heard.guest)
                "This call is now about the guest car, ${heard.guest.spoken ?: "with no make, model, or year yet"}, ${heard.guest.reason.said}. " +
                    "It is not in the garage, it has no scans, and nothing about it is saved." +
                    heard.notUnderstood.takeIf { it.isNotEmpty() }?.let { " Not understood: ${it.joinToString("; ")}." }.orEmpty()
            }
        }

    private fun switchToGarage(): String {
        chosen.value = CallCar.Garage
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
