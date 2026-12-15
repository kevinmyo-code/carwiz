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

    fun cutOff(current: OttoTalk?, playing: () -> Boolean) {
        val watched = last?.takeIf { it.talk === current } ?: return
        last = null
        val count = watched.talk.count
        if (!textOnly() && (watched.talk.active || playing()) && count.heardChars < count.shownChars) {
            giveBack(TurnEvent.Unsaid(watched.taken, failed = false))
        }
    }

    private fun said(talk: OttoTalk, finished: Boolean): Boolean {
        val count = talk.count
        if (textOnly() && count.shownChars > 0) return true
        return (if (finished) count.handedChars else count.spokenChars) > 0
    }

    private class Watched(val taken: TakenAlerts, val talk: OttoTalk)
}
