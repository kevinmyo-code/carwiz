package app.otto.voice

internal object SetupReport {
    fun of(result: SetupResult): String = when (result) {
        is SetupResult.Connected -> connected(result)
        is SetupResult.NeedsName -> needsName(result)
        is SetupResult.StillTrying -> "${stageWords(result.stage)} Tell the user in a few words, then call ${OttoTool.ConnectAdapter.toolName} again."
        is SetupResult.Stopped -> "${stopWords(result.reason)} ${result.reason.nextStep}"
    }

    fun guestStopped(stop: SetupStop): String = "${stopWords(stop)} ${stop.guestNextStep}"

    private fun connected(result: SetupResult.Connected): String =
        "Connected to ${result.adapter ?: "the adapter"}, and the first read worked. Tell the user it is connected, unless it already was. " +
            result.switchedTo?.let { "It is plugged into the $it, so this call is now about the $it. Say so first. " }.orEmpty() + codeWords(result.codes)

    private fun needsName(result: SetupResult.NeedsName): String {
        val found = result.found?.let(MovedCarWords::found) ?: return unknownCar(result)
        return "The adapter read a different car: $found ${codeWords(result.codes)} The read is not saved on a car yet. " +
            "Tell the user which car it is, and ask if they want to switch to it. ${MovedCarWords.answers(result.found.likely)}"
    }

    private fun unknownCar(result: SetupResult.NeedsName): String = when (val codes = result.codes) {
        null -> "${(result.adapter ?: "the adapter").replaceFirstChar { it.uppercase() }} read the car, but its trouble codes could not be read in this scan. " +
            "$NOT_SAVED, then call ${OttoTool.ConnectAdapter.toolName} again to read the codes."
        else -> "The first read worked, through ${result.adapter ?: "the adapter"}. ${codeWords(codes)} $NOT_SAVED."
    }

    fun codeWords(codes: List<CarCode>?): String = when {
        codes == null -> "Its trouble codes could not be read in this scan."
        codes.isEmpty() -> "No trouble codes are stored."
        else -> "Trouble codes: ${ScanFacts.codesSaid(codes)}."
    }

    private fun stopWords(stop: SetupStop): String =
        if (stop.adapterAnswered) "The adapter is connected, but the first read did not work." else "The adapter is not connected."

    private fun stageWords(stage: SetupStage): String = when (stage) {
        SetupStage.Searching -> "Still looking for the adapter."
        SetupStage.Reading -> "Found the adapter and reading the car now."
    }

    fun ranByApp(result: SetupResult): String =
        "The app ran ${OttoTool.ConnectAdapter.toolName} by itself, because the Bluetooth permission was missing. The user did not say this. Its answer: ${of(result)}"

    const val PERMISSION_ALLOWED = "The user just allowed the Bluetooth permission on the screen. They did not say anything. Report the result in one or two sentences; do not introduce yourself."

    private val NOT_SAVED = "The read is not saved on a car yet. Ask the user whose car this is, then call ${OttoTool.ManageCar.toolName} with ${CarAction.NameFound.wire} if it is theirs or ${CarAction.NotMine.wire} if it is not"
}
