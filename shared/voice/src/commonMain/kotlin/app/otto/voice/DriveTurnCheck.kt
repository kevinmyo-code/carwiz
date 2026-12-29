package app.otto.voice

internal class DriveTurnCheck(private val textOnly: () -> Boolean, private val giveBack: (TurnEvent.Unsaid) -> Unit) {
    private var last: Watched? = null

    fun watch(taken: TakenAlerts, talk: OttoTalk) {
        last = Watched(taken, talk)
        talk.onEnd { cause ->
            val finished = cause == null
            if (!said(talk, finished)) giveBack(TurnEvent.Unsaid(taken, failed = finished))
        }
    }

    fun saidAgain(before: OttoTalk, again: OttoTalk) {
        last?.takeIf { it.talk === before }?.let { last = Watched(it.taken, again) }
    }

    fun cutOff(current: OttoTalk?, playing: () -> Boolean) {
        val watched = last?.takeIf { it.talk === current } ?: return
        last = null
        val count = watched.talk.count
        if (textOnly() || count.heardChars >= count.shownChars) return
        val audible = runCatching { watched.talk.active || playing() }
        if (audible.getOrDefault(true)) {
            watched.talk.tellHeard(count.heardChars, count.heardChars)
            giveBack(TurnEvent.Unsaid(watched.taken, failed = false))
        }
        audible.getOrThrow()
    }

    private fun said(talk: OttoTalk, finished: Boolean): Boolean {
        val count = talk.count
        if (textOnly() && count.shownChars > 0) return true
        return (if (finished) count.handedChars else count.spokenChars) > 0
    }

    private class Watched(val taken: TakenAlerts, val talk: OttoTalk)
}
