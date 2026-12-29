package app.otto.voice

import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

internal class OttoReplies(
    private val answerer: Answerer,
    private val speechOut: SpeechOut,
    private val lines: Transcript,
    private val timer: TurnTimer,
    private val recovery: TimeoutRecovery,
    private val notices: AppNotices,
    private val textOnly: () -> Boolean,
    private val canResume: () -> Boolean,
    private val showState: (CallState) -> Unit,
) {
    var playedSoFar: CoroutineContext = EmptyCoroutineContext

    suspend fun answer(
        scope: CoroutineScope,
        asker: TurnAsker,
        turn: suspend () -> ModelMessage.FromUser,
        asking: () -> Unit = {},
        early: SpeculationSlot? = null,
        acknowledged: Boolean = false,
    ): OttoTalk = with(scope) {
        val heard = if (acknowledged) CompletableDeferred<FinalWords>() else null
        var answered: ModelMessage.FromUser? = null
        var guessed: Speculation? = null
        val count = TalkCount()
        val silentHold = SilentHold(count)
        val tellHeard: (Int, Int) -> Unit = { spoken, heard -> answered?.let { answerer.heard(it, seen(count.shownChars, spoken), seen(count.shownChars, heard)) } }
        val answering = recovery.answerOnceWarm(scope, asker, turn) { asked ->
            asking()
            answered = asked
            guessed = early?.take()
            (asked as? ModelMessage.UserSaid)?.let { heard?.complete(FinalWords(it.text, guessReady = guessed?.readyFor(it) == true)) }
            answerer.answer(asked, guessed)
        }
        val trim = trimOnCut(timer::replyCut)
        val onCut: (CutReason, Int, Int, Int) -> Unit = { reason, shownChars, spokenChars, heardChars ->
            trim(reason, shownChars, spokenChars, heardChars)
            tellHeard(spokenChars, heardChars)
        }
        var speaking: Job? = null
        val replying = launch {
            val shown = lines.ottoSaying(answering).onEach { reply ->
                count.shown(reply)
                if (count.isFrozen) tellHeard(count.spokenChars, count.heardChars)
            }
            val brokeOff = { tellHeard(if (count.isFrozen) count.spokenChars else count.handedChars, count.heardChars) }
            replyUntilPaused(shown, count, asker, heard, silentHold, brokeOff) { voice ->
                speaking = voice
                if (count.isFrozen) voice.cancel()
            }
        }
        launch(playedSoFar) { count.followHeard(replying, { speechOut.playing }, { seen(count.shownChars, count.heardChars) }) { heard -> answered?.let { answerer.played(it, heard) } } }
        if (early != null) {
            replying.invokeOnCompletion {
                early.drop()
                guessed?.discard(SpeculationLoss.Unused)
            }
        }
        replying.invokeOnCompletion { notices.quiet() }
        OttoTalk(replying, count, asker, onCut, canResume = canResume(), silence = { speaking?.cancel() }, tellHeard = tellHeard, answering = { answered }, silentHold = silentHold)
    }

    suspend fun replyUntilPaused(answer: Flow<ReplyText>, count: TalkCount, asker: TurnAsker, heard: Deferred<FinalWords>?, silentHold: SilentHold = SilentHold(count), brokeOff: () -> Unit = {}, speaking: (Job) -> Unit) {
        showState(CallState.Thinking)
        recovery.apologiseWhenVendorFails(asker, afterTrouble = { answerer.interrupted(); brokeOff() }) {
            coroutineScope {
                val words = Channel<ReplyText>(Channel.UNLIMITED)
                val said = silentHold.held(words.receiveAsFlow())
                speaking(launch { speechOut.speak(said, count::spoken, count.guard, asker, heard, silentHold::over) { showState(CallState.Speaking) } })
                try {
                    answer.collect { words.send(it) }
                    count.allWritten()
                } finally {
                    words.close()
                }
            }
        }
        showState(CallState.Listening)
    }

    fun trimOnCut(mark: (reason: CutReason, shownChars: Int, spokenChars: Int) -> Unit): (CutReason, Int, Int, Int) -> Unit {
        val firstLine = lines.nextLine
        return { reason, shownChars, spokenChars, _ ->
            mark(reason, shownChars, spokenChars)
            lines.ottoCut(firstLine, seen(shownChars, spokenChars))
        }
    }

    fun seen(shownChars: Int, spokenChars: Int): Int = if (textOnly()) shownChars else spokenChars
}
