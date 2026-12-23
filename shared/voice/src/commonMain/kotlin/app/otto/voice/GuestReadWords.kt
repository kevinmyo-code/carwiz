package app.otto.voice

internal object GuestReadWords {
    fun told(guest: GuestCar, scan: GuestScan): String =
        "The adapter read the guest car${guest.spoken?.let { ", $it" }.orEmpty()}, and nothing from the read is saved. " +
            SetupReport.codeWords(scan.codes) + " The car facts now hold this read." + GuestVinWords.check(guest)?.let { " $it" }.orEmpty() + frameWords(scan.frame)

    fun lastInOwnCar(car: String): String =
        "Not read yet: this adapter last read the user's own $car, which gave no VIN, and the link has stayed open since. Ask the user whether " +
            "the adapter is in this guest car now. If they say it is, call ${OttoTool.ManageCar.toolName} with ${CarAction.NotMine.wire}. If not, " +
            "ask them to plug it into this car, then call ${OttoTool.ConnectAdapter.toolName} again."

    val IN_GUEST_CAR = "Noted: the adapter is in the guest car. Call ${OttoTool.ConnectAdapter.toolName} now to read it."

    private fun frameWords(frame: StoredFrame): String = (frame as? StoredFrame.Frame)?.let {
        " They include the freeze frame for ${it.code}. When you say what you found, also say what the engine was doing when ${it.code} set."
    }.orEmpty()
}
