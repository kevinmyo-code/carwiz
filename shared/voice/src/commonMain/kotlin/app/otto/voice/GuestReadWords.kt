package app.otto.voice

internal object GuestReadWords {
    fun told(car: CarSnapshot, scan: GuestScan): String =
        "The adapter read the guest car${(car as? CarSnapshot.Guest)?.guest?.spoken?.let { ", $it" }.orEmpty()}, and nothing from the read is saved. " +
            SetupReport.codeWords(scan.codes) + " The car facts now hold this read." + frameWords(scan.frame)

    private fun frameWords(frame: StoredFrame): String = (frame as? StoredFrame.Frame)?.let {
        " They include the freeze frame for ${it.code}. When you say what you found, also say what the engine was doing when ${it.code} set."
    }.orEmpty()
}
