package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll

class SpokenQuestion(private val lines: Transcript) {
    private val shown = mutableListOf<String>()
    private val finals = mutableListOf<Deferred<Result<String>>>()

    fun saying(text: String) {
        if (shown.isEmpty()) shown += text else shown[shown.lastIndex] = text
        lines.userSaying(joined(shown))
    }

    val unasked: Boolean get() = finals.isNotEmpty()

    fun guess(): ModelMessage.UserSaid? = joined(shown).takeIf { it.isNotBlank() }?.let(ModelMessage::UserSaid)

    fun paused(scope: CoroutineScope, finalText: suspend () -> String) {
        if (shown.isEmpty()) shown += ""
        val part = shown.lastIndex
        finals += scope.async {
            val heard = try {
                Result.success(finalText())
            } catch (trouble: VendorTrouble) {
                Result.failure(trouble)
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
        if (words.isNotEmpty()) return ModelMessage.UserSaid(joined(words))
        lines.userNotHeard()
        forget()
        throw checkNotNull(heard.lastOrNull()?.exceptionOrNull()) { "a question was asked before the user paused" }
    }

    suspend fun heardNothing(): Boolean = finals.toList().awaitAll().all { it.exceptionOrNull() is NoWordsHeard }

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

    private fun joined(parts: List<String>) = parts.filter { it.isNotBlank() }.joinToString(" ")
}
