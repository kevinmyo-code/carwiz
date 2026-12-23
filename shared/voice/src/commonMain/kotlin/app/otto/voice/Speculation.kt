package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.launch

class Speculation private constructor(private val live: LiveBlock, private val playbooks: PlaybooksAhead, private val guess: ModelMessage.UserSaid, private val timer: TurnTimer) {
    private val guessed = CompletableDeferred<ModelRequest?>()
    private val events = Channel<ModelEvent>(Channel.UNLIMITED)
    private val firstEvent = CompletableDeferred<TimeMark>()
    private val failed = CompletableDeferred<Unit>()
    private val firstSentence = FirstSentence()
    private val started = timer.stopwatch()
    private var settled = false
    private lateinit var streaming: Job

    suspend fun take(asked: ModelRequest): Flow<ModelEvent>? {
        settled = true
        val guess = guessed.await()
        val loss = when {
            guess == null -> SpeculationLoss.Failed
            !asksTheSame(guess, asked) -> SpeculationLoss.Changed
            failed.isCompleted -> SpeculationLoss.Failed
            else -> null
        }
        if (loss != null) {
            streaming.cancel()
            timer.speculationDiscarded(loss)
            return null
        }
        timer.speculationKept(saved())
        return events.consumeAsFlow()
    }

    fun guesses(words: ModelMessage.UserSaid): Boolean = wordsOf(guess) == wordsOf(words)

    fun readyFor(words: ModelMessage.UserSaid): Boolean = guesses(words) && firstSentence.isWhole && !failed.isCompleted

    fun liveFor(turn: ModelMessage.FromUser): LiveBlock? = live.takeIf { isFor(turn) }

    fun playbooksFor(turn: ModelMessage.FromUser): PlaybooksAhead? = playbooks.takeIf { isFor(turn) }

    private fun isFor(turn: ModelMessage.FromUser): Boolean = turn is ModelMessage.UserSaid && guesses(turn)

    fun discard(loss: SpeculationLoss) {
        streaming.cancel()
        if (settled) return
        settled = true
        timer.speculationDiscarded(loss)
    }

    private suspend fun stream(model: LanguageModel, request: suspend () -> ModelRequest) {
        try {
            model.stream(request().also { guessed.complete(it) }).collect {
                firstEvent.complete(timer.stopwatch())
                firstSentence.feed(it)
                events.send(it)
            }
            events.close()
        } catch (e: CancellationException) {
            events.cancel()
            throw e
        } catch (e: Exception) {
            failed.complete(Unit)
            events.close(e)
        }
    }

    private suspend fun saved(): Duration {
        val ahead = started.elapsedNow()
        if (!firstEvent.isCompleted) return ahead
        return ahead - firstEvent.await().elapsedNow()
    }

    private fun asksTheSame(guessed: ModelRequest, asked: ModelRequest): Boolean =
        withoutTheQuestion(asked.copy(car = guessed.car, live = live)) == withoutTheQuestion(guessed) && wordsOf(asked) == wordsOf(guessed)

    companion object {
        fun start(
            scope: CoroutineScope,
            model: LanguageModel,
            guess: ModelMessage.UserSaid,
            live: LiveBlock,
            timer: TurnTimer,
            playbooks: PlaybooksAhead = PlaybooksAhead.None,
            request: suspend () -> ModelRequest,
        ): Speculation {
            val speculation = Speculation(live, playbooks, guess, timer)
            timer.speculationStarted(wordsOf(guess).length)
            speculation.streaming = scope.launch { speculation.stream(model, request) }
            speculation.streaming.invokeOnCompletion { speculation.guessed.complete(null) }
            return speculation
        }

        private fun withoutTheQuestion(request: ModelRequest) =
            questionAt(request).let { question -> request.copy(conversation = request.conversation.filterIndexed { at, _ -> at != question }) }

        private fun wordsOf(request: ModelRequest): String? = (request.conversation.getOrNull(questionAt(request)) as? ModelMessage.UserSaid)?.let(::wordsOf)

        private fun questionAt(request: ModelRequest): Int = request.conversation.indexOfLast { it is ModelMessage.FromUser }

        private fun wordsOf(said: ModelMessage.UserSaid): String {
            val text = said.text.lowercase().replace(MINUS_SIGN, '-')
            return text.indices
                .map { if (text[it].isLetterOrDigit() || isMinusSign(text, it)) text[it] else ' ' }
                .joinToString("")
                .split(' ')
                .filter { it.isNotEmpty() }
                .joinToString(" ")
        }

        private const val MINUS_SIGN = '\u2212'

        private fun isMinusSign(text: String, at: Int): Boolean =
            text[at] == '-' && text.getOrNull(at + 1)?.isDigit() == true && text.getOrNull(at - 1)?.isLetterOrDigit() != true
    }
}
