package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

class SpokenQuestion(private val lines: Transcript, private val timer: TurnTimer, private val wordsSoFar: WordsSoFar) {
    private val shown = mutableListOf<String?>()
    private val finals = mutableListOf<Deferred<Result<String>>>()

    var due = false
        private set

    fun saying(text: String) {
        if (shown.isEmpty()) shown += text else shown[shown.lastIndex] = text
        lines.userSaying(joined(shown))
    }

    val unasked: Boolean get() = finals.isNotEmpty()
    val isNod: Boolean get() = null !in shown && NodWords.isNod(joined(shown))
    val mayBecomeNod: Boolean get() = NodWords.mayBecomeNod(joined(shown))

    fun guess(): ModelMessage.UserSaid? = joined(shown).takeIf { it.isNotBlank() }?.let(ModelMessage::UserSaid)

    fun paused(scope: CoroutineScope, guessed: (ModelMessage.UserSaid) -> Unit, finalText: suspend (interimSeen: () -> Boolean, soFar: (String) -> Unit) -> String) {
        due = true
        if (shown.isEmpty()) shown += null
        val part = shown.lastIndex
        finals += scope.async {
            val late = Channel<String>(Channel.CONFLATED)
            val following = launch {
                for (words in late) {
                    shown[part] = words
                    lines.userSaying(joined(shown))
                    guess()?.let(guessed)
                }
            }
            val heard = try {
                Result.success(finalText({ !shown[part].isNullOrBlank() }) { late.trySend(it) })
            } catch (trouble: VendorTrouble) {
                lastInterim(part, trouble)
            } finally {
                following.cancel()
            }
            shown[part] = heard.getOrDefault("")
            lines.userSaying(joined(shown))
            heard
        }
    }

    fun resumed(stillUnasked: Boolean) {
        due = false
        if (!stillUnasked) forget()
        if (shown.isNotEmpty()) shown += null
    }

    suspend fun whole(): ModelMessage.UserSaid {
        val heard = finals.toList().awaitAll()
        val words = heard.mapNotNull { it.getOrNull() }
        if (words.isNotEmpty()) return ModelMessage.UserSaid(joined(words).also(::noteWhoSpoke))
        lines.userNotHeard()
        forget()
        val troubles = heard.mapNotNull { it.exceptionOrNull() }
        throw troubles.lastOrNull { it !is NothingHeard } ?: checkNotNull(troubles.lastOrNull()) { "a question was asked before the user paused" }
    }

    suspend fun missingWords(): WordsMissing? {
        val heard = finals.toList().awaitAll()
        if (heard.any { it.isSuccess }) return null
        return heard.mapNotNull { it.exceptionOrNull() as? VendorTrouble }.lastOrNull()?.let(WordsMissing::of)
    }

    fun asked() = clear()

    fun waitsForOttoToFinish() {
        due = false
    }

    fun wentBy(): ModelMessage.UserSaid {
        wordsSoFar.userSpoke()
        return ModelMessage.UserSaid(joined(shown)).also { clear() }
    }

    fun forget() {
        finals.forEach { it.cancel() }
        clear()
    }

    private fun clear() {
        due = false
        lines.userDone()
        shown.clear()
        finals.clear()
    }

    private fun lastInterim(part: Int, trouble: VendorTrouble): Result<String> {
        val interim = shown[part]
        if (interim.isNullOrBlank()) return Result.failure(trouble)
        timer.finalFromInterim(interim.length, WordsMissing.of(trouble))
        return Result.success(interim)
    }

    private fun noteWhoSpoke(said: String) {
        if (!lines.ottoJustSaid(said)) wordsSoFar.userSpoke()
    }

    private fun joined(parts: List<String?>) = parts.filterNot { it.isNullOrBlank() }.joinToString(" ")
}
