package app.otto.voice

internal object GuestCarFacts {
    const val NO_VERDICT =
        "- The user may buy this car. Never say whether to buy it. Give what you found, worst first, say what an OBD read " +
            "cannot see, such as rust, accident damage, fluids, tyres, and brakes, and suggest an inspection by a mechanic " +
            "before they buy."

    fun lines(guest: GuestCar): List<String> = listOfNotNull(carLine(guest), rule, NO_VERDICT.takeIf { guest.reason == GuestReason.Buying })

    fun carLine(guest: GuestCar): String =
        "- Guest car (${guest.reason.said}, not in the garage): " +
            (guest.spoken?.let { "$it, as the user said" } ?: "the user has not said its make, model, or year") + "; no scans."

    private val rule =
        "- While a guest car is active, talk only about it, and do not bring up the user's own car unless the user does. " +
            "Nothing about a guest car is saved, and the adapter cannot read it yet, so help from what the user describes. " +
            "If the user says they own it or bought it, offer to add it to their garage, which they do with Add car in the app. " +
            "When the user wants to talk about their own car again, call ${OttoTool.UseGarageCar.toolName}."
}
