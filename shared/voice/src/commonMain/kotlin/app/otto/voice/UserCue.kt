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
}
