package app.otto.voice

import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

sealed interface ParameterType {
    data object Integer : ParameterType
    data object Number : ParameterType
    data object Text : ParameterType
    data object YesNo : ParameterType
    data class OneOf(val values: List<String>) : ParameterType
}

data class ToolParameter(val name: String, val type: ParameterType, val description: String, val required: Boolean = true)

enum class OttoTool(val toolName: String, val route: ToolRoute, val wait: ToolWait, val description: String, val parameters: (Units) -> List<ToolParameter>) {
    SummarizeLiveData(
        "summarize_live_data",
        ToolRoute.Task(CarTask.SummarizeLiveData),
        ToolWait.Background,
        "Summarize the car's live values over the last few seconds of this call: the lowest, the highest, and " +
            "the newest value of each, with when each happened. Use it after a road test or when the user " +
            "describes something the car just did.",
        { listOf(ToolParameter(SECONDS_ARGUMENT, ParameterType.Integer, "How many seconds back to look, from 10 to 300.")) },
    ),
    SaveCarDetails(
        "save_car_details",
        ToolRoute.Task(CarTask.SaveCarDetails),
        ToolWait.Inline,
        "Save details about the user's car that the user just told you, such as its make, model, year, engine, " +
            "fuel type, or what the odometer shows. Send only the details the user gave.",
        CarDetailsArguments::parameters,
    ),
    LogService(
        "log_service",
        ToolRoute.Task(CarTask.LogService),
        ToolWait.Inline,
        "Save a service or repair to the car's maintenance log, such as an oil change the user just told you about: what was done, " +
            "when, the mileage if they know it, and any cost, shop, or note they give. Also note an item the user does not know or wants to skip.",
        ServiceArguments::parameters,
    ),
    EditService(
        "edit_service",
        ToolRoute.Task(CarTask.EditService),
        ToolWait.Inline,
        "Change an entry in the car's maintenance log when the user corrects or adds to it: what was done, when, the mileage, the cost, who did it, or the note. Send " +
            "only what the user changed; the rest of the entry stays as it is.",
        ServiceArguments::editParameters,
    ),
    DeleteService(
        "delete_service",
        ToolRoute.DeleteService,
        ToolWait.Inline,
        "Delete an entry from the car's maintenance log when the user asks you to. The first call deletes nothing: it gives " +
            "the entry to read back and ask about. Call it again for the same entry only if the user says yes on their next turn.",
        { listOf(ServiceArguments.entryParameter("delete")) },
    ),
    ReadFreezeFrame(
        "read_freeze_frame",
        ToolRoute.Task(CarTask.ReadFreezeFrame),
        ToolWait.Background,
        "Read the freeze frame: the snapshot of engine values the car saved when a trouble code set, such as engine " +
            "speed, load, coolant temperature, fuel trims, and vehicle speed at that moment. It is read from the car " +
            "when the call starts.",
        { emptyList() },
    ),
    ReadMonitorTests(
        "read_monitor_tests",
        ToolRoute.Task(CarTask.ReadMonitorTests),
        ToolWait.Background,
        "Read the car's on-board monitor test results: misfire counts per cylinder, and the catalyst, oxygen sensor, " +
            "EGR, and EVAP tests with their limits and whether each passed. It is read from the car when the call " +
            "starts. Use it for a misfire, a rough idle, an emissions test, or a code about one of these systems.",
        { emptyList() },
    ),
    ConnectAdapter(
        "connect_adapter",
        ToolRoute.Task(CarTask.ConnectAdapter),
        ToolWait.Inline,
        "Find the user's OBD adapter, connect to it, and read the car once to check that it works. Call it once the adapter " +
            "is plugged in and the ignition is on. With the adapter already connected, it scans the car again, so call it when the user " +
            "asks for a new scan. It says whether the first read worked and what it found, or why it stopped " +
            "and what to do next.",
        { emptyList() },
    ),
    FindObdPort(
        "find_obd_port",
        ToolRoute.Task(CarTask.FindObdPort),
        ToolWait.Background,
        "Look up where the OBD port is on the user's car, from its make, model, and year. It says whether the location " +
            "is checked, that the car has no OBD-II port, or that the car is not in the table.",
        { emptyList() },
    ),
    LookUpKnownIssues(
        "look_up_known_issues",
        ToolRoute.Task(CarTask.LookUpKnownIssues),
        ToolWait.Background,
        "Look up the safety recalls and owner complaints filed with NHTSA, the US safety agency, for the user's car, by its " +
            "make, model, and year. The records are loaded when the call starts. It marks each finding with its kind, and says " +
            "when the records are out of date, not available, or do not cover the car.",
        { emptyList() },
    ),
    Consult(
        "consult",
        ToolRoute.Consult,
        ToolWait.Background,
        "Get a deeper look at a hard diagnosis from a stronger model that reasons over all the car's facts together. It can " +
            "take up to half a minute. It reads the user's own words. When the user asks for a deeper look, it runs at once. Otherwise, when a " +
            "deeper look may help, it speaks a short offer to the user and ends your turn, and it runs only when the user answers that " +
            "offer with a plain yes on their next turn.",
        { ConsultAsked.parameters },
    ),
    SendFeedback(
        "send_feedback",
        ToolRoute.Feedback,
        ToolWait.Inline,
        "Send the user's suggestion or problem report about this app to the team. Call it only when the user asks to tell the " +
            "team something, never on your own, even when the user sounds frustrated. Call it as soon as you know what they want " +
            "to say. The app then reads your summary back and asks whether to send it, and sends it only if the user says yes on " +
            "their next turn. Never say feedback is sent or being sent unless a result of this tool on this turn says Sent. " +
            "The team reads feedback but does not reply.",
        { FeedbackAsked.parameters },
    ),
    WatchDrive(
        "watch_drive",
        ToolRoute.WatchDrive,
        ToolWait.Inline,
        "Turn the drive watch on when the user asks you to keep an eye on the car while they drive, or to tell them if " +
            "anything changes, and off when they ask you to stop. While it is on, the app tells you when a new trouble code " +
            "sets, the fuel trims move a lot, or the car stops answering, so you can tell the user. It stops when the call " +
            "ends. Overheating is always told.",
        {
            listOf(
                ToolParameter(
                    DriveCallWatch.ARGUMENT,
                    ParameterType.OneOf(listOf(DriveCallWatch.ON, DriveCallWatch.OFF)),
                    "${DriveCallWatch.ON} to start watching the drive, ${DriveCallWatch.OFF} to stop.",
                ),
            )
        },
    ),
    UseAnotherCar(
        "use_another_car",
        ToolRoute.Switch(CarSwitch.AnotherCar),
        ToolWait.Inline,
        "Switch this call to a car that is not the user's own.",
        GuestCarArguments::parameters,
    ),
    UseGarageCar(
        "use_garage_car",
        ToolRoute.Switch(CarSwitch.GarageCar),
        ToolWait.Inline,
        "Switch this call back to the user's own car when they want to talk about it again, such as \"back to my Accord\". " +
            "It says which car the call is about now.",
        { emptyList() },
    ),
    ClearCodes(
        "clear_codes",
        ToolRoute.ClearCodes,
        ToolWait.Inline,
        "Clear the stored trouble codes and turn off the check engine light, when the user asks you to. The app warns the user " +
            "and asks them first.",
        { emptyList() },
    ),
    CodePlaybook(
        "code_playbook",
        ToolRoute.Task(CarTask.CodePlaybook),
        ToolWait.Background,
        "Look up the app's checked playbook for a trouble code: likely causes in order, the fix, a rough cost, and a short guided " +
            "live test when there is one. Call it again after the user does the test steps; it reads the live data and gives the " +
            "verdict. A code without a playbook says so.",
        { listOf(ToolParameter(CODE_ARGUMENT, ParameterType.Text, "The trouble code, such as P0171.")) },
    ),
    SetServiceInterval(
        "set_service_interval",
        ToolRoute.SetServiceInterval,
        ToolWait.Inline,
        "Change how often a service is due on the user's car. The first call saves nothing: it gives the change to read back " +
            "and ask about. Call it again with the same values only if the user says yes on their next turn.",
        ServiceArguments::intervalParameters,
    ),
    LinkFix(
        "link_fix",
        ToolRoute.Task(CarTask.LinkFix),
        ToolWait.Inline,
        "Link the repair just saved with ${LogService.toolName} to the open diagnosis for a trouble code, when the user says it was for that code.",
        { LinkFixTool.parameters },
    ),
    RepairGuide(
        "repair_guide",
        ToolRoute.Task(CarTask.RepairGuide),
        ToolWait.Inline,
        "Look up the app's checked do-it-yourself repair guides for the user's car, by its make, model, year, and engine. " +
            "Without a guide id, it lists the guides that fit the car, each with the problem and signs it fixes, how hard it is, " +
            "and how long it takes. With an id from that list, it gives the full guide: tools, parts, cautions, and numbered steps.",
        { listOf(ToolParameter(GUIDE_ARGUMENT, ParameterType.Text, "The id of a guide from the list. Leave it out to list the guides that fit the car.", required = false)) },
    ),
    ReadDriveHistory(
        "read_drive_history",
        ToolRoute.Task(CarTask.ReadDriveHistory),
        ToolWait.Background,
        "Read the readings saved from the user's car on its recorded drives over the last few days: for each day, the drives " +
            "and minutes driven, the low, high, and average of each reading, such as coolant temperature, fuel trims, and voltage, " +
            "and the codes that set. It needs no adapter. Use it when the user asks about past drives or the history, or when a " +
            "code's cause would show over time, such as a slow warm-up, a fuel trim, or battery voltage, and the adapter is not connected.",
        { listOf(ToolParameter(DAYS_ARGUMENT, ParameterType.Integer, "How many days back to look, from ${DAYS.first} to ${DAYS.last}. Leave it out for the last ${DEFAULT_DAYS}.", required = false)) },
    ),
    ManageCar(
        "manage_car",
        ToolRoute.ManageCar,
        ToolWait.Inline,
        "Change the cars in the user's garage when the user asks you to: switch this call to another one, add, rename, or delete one, save " +
            "a VIN the user reads out, or say whose car the adapter just found. The first call of delete and of set_vin changes nothing: " +
            "it gives you what to ask. Call it again with the same values only if the user says yes on their next turn.",
        { ManageCarArguments.parameters },
    ),
    CheckFluidLeak(
        "check_fluid_leak",
        ToolRoute.Task(CarTask.CheckFluidLeak),
        ToolWait.Inline,
        "Look up the app's checked places where a fluid leaks on the car this call is about, in the order to check them, with the " +
            "safety warning for that fluid. Use it for a fluid leak, a spot under the car, or a burning oil, sweet, or fuel smell. " +
            "It is not for vacuum or boost leaks.",
        { listOf(ToolParameter(FLUID_ARGUMENT, ParameterType.OneOf(FluidLeakReport.FLUIDS), "The fluid that leaks, or not_sure if the user cannot tell.")) },
    ),
    ControlApp(
        "control_app",
        ToolRoute.ControlApp,
        ToolWait.Inline,
        "Work the app and this call for the user: open a screen or a share page, take or choose a photo, mute, turn the speaker on " +
            "or off, show the chat, hang up, find or forget an adapter, or change a setting. Say only what its answer says happened. " +
            "For signing in or out, the account, or deleting data or uploads, open settings: the user does those by hand.",
        { AppControlArguments.parameters },
    ),
    Forget(
        "forget",
        ToolRoute.Forget,
        ToolWait.Inline,
        "Forget a note you kept from earlier calls, or delete past calls, when the user asks you to. For one note or one call, call it first " +
            "without a number to get the list. Everything but a single note is asked first: the first call changes nothing and gives you what to ask.",
        { ForgetArguments.parameters },
    ),
    TroubleshootApp(
        "troubleshoot_app",
        ToolRoute.Task(CarTask.TroubleshootApp),
        ToolWait.Inline,
        TroubleshootAppTool.DESCRIPTION,
        { TroubleshootAppTool.parameters },
    ),
    ;

    companion object {
        private val SECONDS = 10..300
        const val SECONDS_ARGUMENT = "seconds"
        const val CODE_ARGUMENT = "code"
        const val GUIDE_ARGUMENT = "guide"
        private val DAYS = 1..30
        private const val DEFAULT_DAYS = 7
        const val DAYS_ARGUMENT = "days"
        const val FLUID_ARGUMENT = "fluid"

        private fun historyDays(said: String?): Int? =
            if (said == null) DEFAULT_DAYS else said.toDoubleOrNull()?.toInt()?.coerceIn(DAYS)

        fun named(name: String): OttoTool = entries.firstOrNull { it.toolName == name } ?: error("no tool is named $name")

        fun onCar(call: ModelEvent.ToolCall): ToolRoute.OnCar =
            named(call.name).route as? ToolRoute.OnCar ?: error("${call.name} runs through its own part of the call, never through CarTools")

        fun task(call: ModelEvent.ToolCall): CarTask =
            (onCar(call) as? ToolRoute.Task)?.task ?: error("${call.name} runs through CallCarTools, which holds the call's car, never through the car's own tools")

        suspend fun answer(call: ModelEvent.ToolCall, ports: ToolPorts, units: Units, now: Instant, zone: TimeZone): ToolAnswer = with(ports) {
            when (task(call)) {
                CarTask.SummarizeLiveData -> ToolAnswer.Told(
                    call.arguments[SECONDS_ARGUMENT]?.toDoubleOrNull()?.toInt()
                        ?.let { LiveReport.summary(readings.live(), it.coerceIn(SECONDS)) }
                        ?: "No summary: seconds must be a whole number from ${SECONDS.first} to ${SECONDS.last}.",
                )
                CarTask.SaveCarDetails -> CarDetailsTool.save(call.arguments, book, car().knownDetails, units, now, zone)
                CarTask.LogService -> LogServiceTool.log(call.arguments, maintenance, book, car().ownSetup?.openCodedDiagnoses.orEmpty(), units, now, zone)
                CarTask.EditService -> EditServiceTool.edit(call.arguments, car().ownSetup?.log, maintenance, book, units, now, zone)
                CarTask.ReadFreezeFrame -> FreezeFrameReport.answer(readings.freezeFrame())
                CarTask.ReadMonitorTests -> readings.monitorTests().let { ToolAnswer.Told(MonitorTestsReport.of(it), LookUpCards.monitorTests(it)) }
                CarTask.ConnectAdapter -> setup.connect().let { ToolAnswer.Told(SetupReport.of(it), CarCards.found(it)) }
                CarTask.FindObdPort -> PortReport.of(car(), locations)
                CarTask.LookUpKnownIssues -> issues.answer(car(), zone)
                CarTask.CodePlaybook -> call.arguments[CODE_ARGUMENT]?.let { PlaybookReport.answer(playbooks.lookUp(it)) } ?: ToolAnswer.Told(PlaybookReport.NO_CODE)
                CarTask.LinkFix -> LinkFixTool.link(call.arguments, car(), maintenance)
                CarTask.RepairGuide -> RepairGuideReport.of(car(), guides, call.arguments[GUIDE_ARGUMENT])
                CarTask.ReadDriveHistory -> historyDays(call.arguments[DAYS_ARGUMENT])
                    ?.let { days -> history.lastDays(days).let { ToolAnswer.Told(DriveHistoryReport.of(it, now, zone), LookUpCards.drives(it)) } }
                    ?: ToolAnswer.Told("No history read: days must be a whole number from ${DAYS.first} to ${DAYS.last}.")
                CarTask.CheckFluidLeak -> FluidLeakReport.of(car(), leaks, call.arguments[FLUID_ARGUMENT])
                CarTask.TroubleshootApp -> ToolAnswer.Told(TroubleshootAppTool.answer(call.arguments[TroubleshootAppTool.TROUBLE_ARGUMENT], checkup, readings.live(), now))
            }
        }
    }
}

val ModelEvent.ToolCall.switchesCar: Boolean get() = OttoTool.entries.firstOrNull { it.toolName == name }?.route.let { it is ToolRoute.Switch || it == ToolRoute.ManageCar }

val ModelEvent.ToolCall.wait: ToolWait get() = OttoTool.entries.firstOrNull { it.toolName == name }?.wait ?: ToolWait.Inline
