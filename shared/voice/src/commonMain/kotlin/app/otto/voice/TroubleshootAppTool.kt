package app.otto.voice

import kotlin.time.Instant

internal object TroubleshootAppTool {
    const val TROUBLE_ARGUMENT = "trouble"

    const val DESCRIPTION =
        "Check this app and phone when the user has trouble with the app, or with an adapter that keeps dropping or gives no data. " +
            "It changes nothing. It gives the app's state for that trouble and checked help for this phone."

    val parameters = listOf(
        ToolParameter(TROUBLE_ARGUMENT, ParameterType.OneOf(AppTrouble.entries.map { it.wire }), "The kind of trouble. saved_data is cars, the logbook, notes, or past calls."),
    )

    suspend fun answer(said: String?, checkup: AppCheckup, live: LiveWindow, now: Instant): String {
        val trouble = AppTrouble.heard(said)
        val phone = checkup.phone.kind
        val state = CheckupReport.lines(trouble.shows, phone, checkup.phone.read(), checkup.link(), live, now)
        return buildList {
            if (state.isNotEmpty()) add("Checked just now:")
            state.mapTo(this) { "- $it" }
            add("Help for this ${named(phone)}:")
            HelpSheet.lines(trouble, phone).mapTo(this) { "- $it" }
            add(HOW_TO_TELL)
        }.joinToString("\n")
    }

    private fun named(phone: PhoneKind) = when (phone) {
        PhoneKind.Android -> "Android phone"
        PhoneKind.Iphone -> "iPhone"
    }

    private val HOW_TO_TELL =
        "Say what the check found that matters, then one step at a time, never the whole list. Give steps on the phone or at the port only " +
            "while the car is parked. Where the help names ${OttoTool.ControlApp.toolName}, offer to do that step, " +
            "and do it once the user wants it. Something not known is not fine: say you could not check it. If this does not solve it, " +
            "say so plainly. Call ${OttoTool.SendFeedback.toolName} only when the user asks to tell the team, and never offer it."
}
