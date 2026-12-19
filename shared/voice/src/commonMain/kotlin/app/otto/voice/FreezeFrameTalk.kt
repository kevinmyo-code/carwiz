package app.otto.voice

internal object FreezeFrameTalk {
    private val NAMED = Regex("freeze[- ]?frame", RegexOption.IGNORE_CASE)
    private val STORED = Regex("\\b(recorded|stored|set)\\b", RegexOption.IGNORE_CASE)

    fun asked(words: String, car: CarSnapshot): StoredFrame.Frame? = saved(car)?.takeIf { NAMED.containsMatchIn(words) }

    fun told(words: String, car: CarSnapshot): StoredFrame.Frame? =
        saved(car)?.takeIf { NAMED.containsMatchIn(words) || (STORED.containsMatchIn(words) && CodeMention.says(words, it.code)) }

    private fun saved(car: CarSnapshot): StoredFrame.Frame? = when (car) {
        CarSnapshot.NoCar, is CarSnapshot.NotScanned -> null
        is CarSnapshot.Guest -> car.guest.scan?.frame as? StoredFrame.Frame
        is CarSnapshot.Scanned -> car.savedFrame?.frame
    }
}
