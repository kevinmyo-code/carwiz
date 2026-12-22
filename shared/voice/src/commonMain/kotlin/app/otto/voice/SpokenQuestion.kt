package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

class SpokenQuestion(private val lines: Transcript, private val timer: TurnTimer, private val wordsSoFar: WordsSoFar) {
    private val shown = mutableListOf<String>()
    private val finals = mutableListOf<Deferred<Result<String>>>()

    fun saying(text: String) {
        if (shown.isEmpty()) shown += text else shown[shown.lastIndex] = text
        lines.userSaying(joined(shown))
    }

    val unasked: Boolean get() = finals.isNotEmpty()

    fun guess(): ModelMessage.UserSaid? = joined(shown).takeIf { it.isNotBlank() }?.let(ModelMessage::UserSaid)

    fun paused(scope: CoroutineScope, guessed: (ModelMessage.UserSaid) -> Unit, finalText: suspend (interimSeen: () -> Boolean, soFar: (String) -> Unit) -> String) {
        if (shown.isEmpty()) shown += ""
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
                Result.success(finalText({ shown[part].isNotBlank() }) { late.trySend(it) })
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
        if (!stillUnasked) forget()
        if (shown.isNotEmpty()) shown += ""
    }

    suspend fun whole(): ModelMessage.UserSaid {
        val heard = finals.toList().awaitAll()
        val words = heard.mapNotNull { it.getOrNull() }
        if (words.isNotEmpty()) return ModelMessage.UserSaid(joined(words)).also(::noteWhoSpoke)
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

    fun forget() {
        finals.forEach { it.cancel() }
        clear()
    }

    private fun clear() {
        lines.userDone()
        shown.clear()
        finals.clear()
    }

    private fun lastInterim(part: Int, trouble: VendorTrouble): Result<String> {
        val interim = shown[part]
        if (interim.isBlank()) return Result.failure(trouble)
        timer.finalFromInterim(interim.length, WordsMissing.of(trouble))
        return Result.success(interim)
    }

    private fun noteWhoSpoke(said: ModelMessage.UserSaid) {
        if (!lines.ottoJustSaid(said.text)) wordsSoFar.userSpoke()
    }

    private fun joined(parts: List<String>) = parts.filter { it.isNotBlank() }.joinToString(" ")
}
