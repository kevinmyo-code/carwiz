package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.launch

internal class ResayAfterHold(
    private val timer: TurnTimer,
    private val answerer: Answerer,
    private val within: Duration,
    private val say: suspend (answer: Flow<ReplyText>, count: TalkCount, asker: TurnAsker, speaking: (Job) -> Unit) -> Unit,
) {
    fun start(scope: CoroutineScope, talk: OttoTalk): OttoTalk? {
        if (talk.pausedFor > within) {
            timer.resayDropped(talk.pausedFor)
            answerer.interrupted()
            talk.cancel(CutReason.Hold)
            return null
        }
        val from = talk.count.heardChars
        val floor = talk.spokenChars
        val again = TalkCount(talk.count.guard)
        talk.count.shownFrom(0).forEach(again::shown)
        timer.stopwatch().let { now -> again.spoken(SpokenSentence(from, now, now)) }
        var speaking: Job? = null
        val saying = scope.launch {
            talk.join()
            talk.count.shownFrom(again.shownChars).forEach(again::shown)
            val rest = again.shownFrom(from)
            if (rest.any { it.words.isNotBlank() } && !again.isFrozen) {
                timer.resumeResay(rest.sumOf { it.words.length })
                say(rest.asFlow(), again, talk.asker) { voice ->
                    speaking = voice
                    if (again.isFrozen) voice.cancel()
                }
            }
            val saidItAll = !again.isFrozen && again.handedChars >= again.text.trimEnd().length
            if (saidItAll) talk.tellHeard(again.shownChars, again.shownChars) else talk.tellHeard(maxOf(floor, again.spokenChars), again.heardChars)
        }
        saying.invokeOnCompletion { if (it != null) talk.stop() }
        talk.handOver()
        return OttoTalk(saying, again, talk.asker, { reason, _, spoken, heard -> talk.cutAt(reason, spoken, heard) }, canResume = true, silence = { speaking?.cancel() }, floor = floor, tellHeard = talk.tellHeard, answering = talk.answering)
    }
}
