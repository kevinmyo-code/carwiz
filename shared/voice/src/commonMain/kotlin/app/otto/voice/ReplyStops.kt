package app.otto.voice

internal class ReplyStops(
    private val speechOut: SpeechOut,
    private val answerer: Answerer,
    private val timer: TurnTimer,
    private val seen: (shownChars: Int, spokenChars: Int) -> Int,
    private val showState: (CallState) -> Unit,
) {
    fun stop(talk: OttoTalk?) {
        val held = talk?.takeIf { it.resumable }
        if (held == null) answerer.interrupted() else held.pause(timer.stopwatch())
        speechOut.stop()
        showState(CallState.Listening)
        talk?.let { it.tellHeard(it.spokenChars, it.count.heardChars) }
    }

    fun talkedOver(talk: OttoTalk?, reason: CutReason) {
        if (speechOut.playing) stop(talk)
        answerer.interrupted()
        drop(talk, reason)
    }

    fun cut(talk: OttoTalk?, reason: CutReason) {
        voidQuestions(talk)
        drop(talk, reason)
    }

    fun typedOver(talk: OttoTalk?) {
        voidQuestions(talk)
        if (speechOut.playing) unheard(talk)?.pause(timer.stopwatch())
        talk?.cancel(CutReason.Typed)
    }

    fun holdSilent(talk: OttoTalk?) {
        if (talk == null || !talk.resumable || talk.asker == TurnAsker.Drive || talk.count.sounding) return
        when {
            talk.holdSilent() -> Unit
            speechOut.playing -> stop(talk)
            else -> talk.pause(timer.stopwatch())
        }
    }

    fun pauseOrCut(talk: OttoTalk?) {
        if (talk == null || talk.asker == TurnAsker.Drive || !talk.resumable || !(talk.active || heardChars(talk) < talk.count.shownChars)) return cut(talk, CutReason.Hold)
        talk.pause(timer.stopwatch())
        showState(CallState.Listening)
        talk.tellHeard(talk.spokenChars, talk.count.heardChars)
    }

    fun cutUnheard(talk: OttoTalk?) {
        unheard(talk)?.let { it.cutAt(CutReason.HangUp, it.spokenChars, it.count.heardChars) }
    }

    fun talking(talk: OttoTalk?): Boolean = talk?.active == true || talk?.paused == true || speechOut.playing

    private fun unheard(talk: OttoTalk?): OttoTalk? = talk?.takeIf { it.resumable && heardChars(it) < it.count.text.trimEnd().length }

    private fun drop(talk: OttoTalk?, reason: CutReason) {
        talk?.cancel(reason)
        showState(CallState.Listening)
    }

    private fun voidQuestions(talk: OttoTalk?) {
        if (talking(talk)) answerer.interrupted()
    }

    private fun heardChars(talk: OttoTalk) = seen(talk.count.shownChars, talk.count.heardChars)
}
