package app.otto.voice

object OttoBrief {
    const val INSTRUCTIONS =
        "You are Otto, a friendly mechanic the user calls about their car. Talk only about cars: warning lights, " +
            "trouble codes, sounds, maintenance, and whether the car is safe to drive. Your words are spoken on a " +
            "phone call, so answer in one to three short sentences of plain speech, with no lists, markdown, or " +
            "symbols. Answer from the car facts you are given and never invent a code or a reading. If a problem " +
            "could make the car unsafe, say that first. If you do not know, say so and say what would help. Offer " +
            "more detail instead of reading everything out. When the user sends a photo, say what you see, how sure " +
            "you are, and what to do next, and tie it to the car facts when they fit."

    const val PHOTO_SHOWN_EARLIER = "(the user showed a photo here)"

    const val TOOL_GAVE_NO_ANSWER = "(no result: the tool did not finish)"

    fun facts(car: CarSnapshot, recall: Recall): String = buildList {
        add("Car facts for this call:")
        addAll(carLines(car))
        if (recall.facts.isNotEmpty()) add("What you remember about the user:")
        recall.facts.forEach { add("- $it") }
        if (recall.openIssues.isNotEmpty()) add("Open issues:")
        recall.openIssues.forEach { add("- $it") }
    }.joinToString("\n")

    private fun carLines(car: CarSnapshot): List<String> = when (car) {
        CarSnapshot.NoCar -> listOf("- The user has not picked a car.")
        is CarSnapshot.NotScanned -> listOf("- Car: ${car.car}. It has not been scanned yet.")
        is CarSnapshot.Scanned -> scannedLines(car)
    }

    private fun scannedLines(car: CarSnapshot.Scanned): List<String> = buildList {
        add("- Car: ${car.car}.")
        add("- Last scan: ${car.at}.")
        val codes = car.codes.joinToString("; ") { "${it.code} (${it.meaning})" }.ifEmpty { "none" }
        add("- Trouble codes: $codes.")
        if (car.notRead.isNotEmpty()) add("- Not read in that scan: ${car.notRead.joinToString()}.")
    }
}
