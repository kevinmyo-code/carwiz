package app.otto.voice

import app.otto.model.Units
import kotlin.time.Instant

sealed interface ParameterType {
    data object Integer : ParameterType
    data object Number : ParameterType
    data object Text : ParameterType
    data object YesNo : ParameterType
    data class OneOf(val values: List<String>) : ParameterType
}

data class ToolParameter(val name: String, val type: ParameterType, val description: String, val required: Boolean = true)

enum class OttoTool(val toolName: String, val description: String, val parameters: (Units) -> List<ToolParameter>) {
    ReadLiveData(
        "read_live_data",
        "Read the newest live value of everything the car reports during this call, such as engine speed, " +
            "vehicle speed, coolant temperature, load, fuel trims, and oxygen sensors, each with its age.",
        { emptyList() },
    ),
    SummarizeLiveData(
        "summarize_live_data",
        "Summarize the car's live values over the last few seconds of this call: the lowest, the highest, and " +
            "the newest value of each, with when each happened. Use it after a road test or when the user " +
            "describes something the car just did.",
        { listOf(ToolParameter("seconds", ParameterType.Integer, "How many seconds back to look, from 10 to 300.")) },
    ),
    SaveCarDetails(
        "save_car_details",
        "Save details about the user's car that the user just told you, such as its make, model, year, engine, " +
            "fuel type, or what the odometer shows. Send only the details the user gave.",
        CarDetailsArguments::parameters,
    ),
    LogService(
        "log_service",
        "Save a service to the car's maintenance log, such as an oil change the user just told you about: what was done, " +
            "when, and the mileage if they know it. Also note an item the user does not know or wants to skip.",
        ServiceArguments::parameters,
    ),
    ReadFreezeFrame(
        "read_freeze_frame",
        "Read the freeze frame: the snapshot of engine values the car saved when a trouble code set, such as engine " +
            "speed, load, coolant temperature, fuel trims, and vehicle speed at that moment. It is read from the car " +
            "when the call starts.",
        { emptyList() },
    ),
    ReadMonitorTests(
        "read_monitor_tests",
        "Read the car's on-board monitor test results: misfire counts per cylinder, and the catalyst, oxygen sensor, " +
            "EGR, and EVAP tests with their limits and whether each passed. It is read from the car when the call " +
            "starts. Use it for a misfire, a rough idle, an emissions test, or a code about one of these systems.",
        { emptyList() },
    ),
    ConnectAdapter(
        "connect_adapter",
        "Find the user's OBD adapter, connect to it, and read the car once to check that it works. Call it once the adapter " +
            "is plugged in and the ignition is on. It says whether the first read worked and what it found, or why it stopped " +
            "and what to do next.",
        { emptyList() },
    ),
    FindObdPort(
        "find_obd_port",
        "Look up where the OBD port is on the user's car, from its make, model, and year. It says whether the location " +
            "is checked, or that the car is not in the table.",
        { emptyList() },
    ),
    LookUpKnownIssues(
        "look_up_known_issues",
        "Look up the safety recalls and owner complaints filed with NHTSA, the US safety agency, for the user's car, by its " +
            "make, model, and year. The records are loaded when the call starts. It marks each finding with its kind, and says " +
            "when the records are out of date, not available, or do not cover the car.",
        { emptyList() },
    ),
    Consult(
        "consult",
        "Get a deeper look at a hard diagnosis from a stronger model that reasons over all the car's facts together. It takes " +
            "about ten seconds. It reads the user's own words. When the user asks for a deeper look, it runs at once. Otherwise, when a " +
            "deeper look may help, it speaks a short offer to the user and ends your turn, and it runs only when the user answers that " +
            "offer with a plain yes on their next turn.",
        { ConsultAsked.parameters },
    ),
    ;

    companion object {
        private val SECONDS = 10..300

        suspend fun answer(call: ModelEvent.ToolCall, ports: ToolPorts, units: Units, now: Instant): String = with(ports) {
            when (entries.firstOrNull { it.toolName == call.name } ?: error("no tool is named ${call.name}")) {
                ReadLiveData -> LiveReport.now(readings.live())
                SummarizeLiveData -> call.arguments["seconds"]?.toDoubleOrNull()?.toInt()
                    ?.let { LiveReport.summary(readings.live(), it.coerceIn(SECONDS)) }
                    ?: "No summary: seconds must be a whole number from ${SECONDS.first} to ${SECONDS.last}."
                SaveCarDetails -> CarDetailsTool.save(call.arguments, book, units, now)
                LogService -> LogServiceTool.log(call.arguments, maintenance, book, units, now)
                ReadFreezeFrame -> FreezeFrameReport.of(readings.freezeFrame())
                ReadMonitorTests -> MonitorTestsReport.of(readings.monitorTests())
                ConnectAdapter -> SetupReport.of(setup.connect())
                FindObdPort -> PortReport.of(car(), locations)
                LookUpKnownIssues -> issues.report(car())
                Consult -> error("${Consult.toolName} runs through ConsultTool, which gates it, never through CarTools")
            }
        }
    }
}
