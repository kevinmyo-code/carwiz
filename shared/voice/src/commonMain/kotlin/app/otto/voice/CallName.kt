package app.otto.voice

import app.otto.model.UserName
import kotlin.coroutines.cancellation.CancellationException

class CallName(private val book: NameBook, private val log: VoiceLog) {
    suspend fun facts(): String? = line(read())

    suspend fun read(): UserName? = try {
        book.name()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failed: Exception) {
        log.write("user name not read: ${failed::class.simpleName}")
        null
    }

    companion object {
        fun line(name: UserName?): String? =
            (name as? UserName.Known)?.let { "- The user's name: ${it.text}. Use it at most once or twice in a call, such as in a greeting." }
    }
}
