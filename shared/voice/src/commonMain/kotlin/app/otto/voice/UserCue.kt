package app.otto.voice

enum class UserCue(val wire: String, val tone: Tone?, val line: String?) {
    Repeat(
        "repeat",
        Tone.Slower,
        "The user asked you to say that again. Start with a few words that say you will, more slowly, then give your last answer again, shorter and in simpler words.",
    ),
    Frustrated(
        "frustrated",
        Tone.Sorry,
        "The user sounds frustrated. Say in a few words that you understand and are sorry, then answer in one or two short sentences.",
    ),
    Swearing("swearing", null, null),
    AdapterPluggedIn(
        "adapter_plugged_in",
        null,
        "The user says the adapter is plugged in. Call ${OttoTool.ConnectAdapter.toolName} now. It reads the car with the engine " +
            "running or with only the ignition on, so never ask the user to turn the engine off.",
    ),
    ServiceSkipped(
        "service_skipped",
        null,
        "The user does not know or wants to skip the service you just talked about. Save that item as not known with " +
            "${OttoTool.LogService.toolName} now.",
    ),
    CodesAsked(
        "codes_asked",
        null,
        "When you explain a trouble code, say the code exactly as the car facts write it, along with what it means. Then call " +
            "${OttoTool.CodePlaybook.toolName} with that code, and follow its causes, fix, and guided test.",
    ),
    TestDone(
        "test_done",
        null,
        "The user says they did the guided test. Call ${OttoTool.CodePlaybook.toolName} again with the same code now, and tell them " +
            "its verdict. Never guess a verdict without it.",
    ),
    GuestUnnamed(
        "guest_unnamed",
        null,
        "The call is about a car the app knows nothing about. Ask which car it is, its make, model, and year, before anything else.",
    ),
}
