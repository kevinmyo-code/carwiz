package app.otto.voice

enum class UserCue(val wire: String, val tone: Tone?, val line: String?) {
    Repeat(
        "repeat",
        Tone.Slower,
        "The user asked you to say that again. Start with a word or two, such as \"Sure\", then give your last answer again, shorter and in simpler words.",
    ),
    Frustrated(
        "frustrated",
        Tone.Sorry,
        "The user sounds frustrated. Say sorry once, in two or three words, then give the answer they were after in one short sentence.",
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
        "Call ${OttoTool.CodePlaybook.toolName} with the car's code now, before you answer, and follow its causes, fix, and guided " +
            "test, the likeliest cause first. If you have not named the code yet in this call, say the code itself exactly as the car facts " +
            "write it, such as P0420, and then what it means in plain words, never its official title.",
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
    AnotherCarNamed(
        "another_car_named",
        null,
        "The user says this call is about a car that is not theirs. Call ${OttoTool.UseAnotherCar.toolName} now, with the details " +
            "they gave, before you ask or say anything else. Never save those details on the user's own car.",
    ),
}
