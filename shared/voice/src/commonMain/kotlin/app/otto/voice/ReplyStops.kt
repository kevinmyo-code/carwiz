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
        talk?.let { it.tellHeard(it.spokenChars, it.count.heardChars) }
    }

    fun stopAndCut(talk: OttoTalk?, reason: CutReason) {
        if (speechOut.playing) stop(talk)
        cut(talk, reason)
    }

    fun cut(talk: OttoTalk?, reason: CutReason) {
        voidQuestions(talk)
        talk?.cancel(reason)
        showState(CallState.Listening)
    }

    fun typedOver(talk: OttoTalk?) {
        voidQuestions(talk)
        if (speechOut.playing) unheard(talk)?.pause(timer.stopwatch())
        talk?.cancel(CutReason.Typed)
    }

    fun holdSilent(talk: OttoTalk?) {
        talk?.takeIf { it.resumable && it.asker != TurnAsker.Drive }?.pause(timer.stopwatch())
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

    private fun unheard(talk: OttoTalk?): OttoTalk? = talk?.takeIf { it.resumable && heardChars(it) < it.count.text.trimEnd().length }

    fun talking(talk: OttoTalk?): Boolean = talk?.active == true || talk?.paused == true || speechOut.playing

    private fun voidQuestions(talk: OttoTalk?) {
        if (talking(talk)) answerer.interrupted()
    }

    private fun heardChars(talk: OttoTalk) = seen(talk.count.shownChars, talk.count.heardChars)
}
