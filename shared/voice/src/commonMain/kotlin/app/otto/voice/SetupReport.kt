package app.otto.voice

internal object SetupReport {
    fun of(result: SetupResult): String = when (result) {
        is SetupResult.Connected -> connected(result)
        is SetupResult.StillTrying -> "${stageWords(result.stage)} Tell the user in a few words, then call ${OttoTool.ConnectAdapter.toolName} again."
        is SetupResult.Stopped -> "The adapter is not connected. ${result.reason.nextStep}"
    }

    private fun connected(result: SetupResult.Connected): String = listOfNotNull(
        "Connected to ${result.adapter}, and the first read worked.",
        result.codes.takeIf { it.isNotEmpty() }?.joinToString("; ", "Trouble codes: ", ".") { "${it.code} (${it.meaning})" } ?: "No trouble codes are stored.",
        NOT_SAVED.takeUnless { result.savedOnACar },
    ).joinToString(" ")

    private fun stageWords(stage: SetupStage): String = when (stage) {
        SetupStage.Searching -> "Still looking for the adapter."
        SetupStage.Reading -> "Found the adapter and reading the car now."
    }

    private const val NOT_SAVED = "The read is not saved on a car yet. The app is asking which car this is, so ask the user to answer it once the car is parked."
}
