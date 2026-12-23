package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.yield

class SilentHold(private val count: TalkCount) {
    private val holding = MutableStateFlow(false)
    private var givenToVoice = 0

    fun hold(): Boolean {
        val notHeardYet = count.text.take(givenToVoice).drop(count.heardChars)
        holding.value = notHeardYet.isBlank()
        return holding.value
    }

    fun letGo() {
        holding.value = false
    }

    suspend fun over() {
        holding.first { !it }
        yield()
    }

    fun held(words: Flow<ReplyText>): Flow<ReplyText> = words.onEach { piece ->
        holding.first { !it }
        givenToVoice += piece.words.length
    }
}
