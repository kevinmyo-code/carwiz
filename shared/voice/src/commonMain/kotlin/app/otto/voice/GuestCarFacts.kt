package app.otto.voice

internal object GuestCarFacts {
    fun lines(guest: GuestCar): List<String> = listOf(carLine(guest), rule)

    fun carLine(guest: GuestCar): String =
        "- Guest car (${guest.reason.said}, not in the garage): " +
            (guest.spoken?.let { "$it, as the user said" } ?: "the user has not said its make, model, or year") + "; no scans."

    private val rule =
        "- While a guest car is active, talk only about it, and do not bring up the user's own car unless the user does. " +
            "Nothing about a guest car is saved, and the adapter cannot read it yet, so help from what the user describes. " +
            "If the user says they own it or bought it, offer to add it to their garage, which they do with Add car in the app. " +
            "When the user wants to talk about their own car again, call ${OttoTool.UseGarageCar.toolName}."
}
