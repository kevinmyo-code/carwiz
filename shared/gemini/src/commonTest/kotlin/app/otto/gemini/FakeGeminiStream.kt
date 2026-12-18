package app.otto.gemini

import app.otto.voice.SseEvents
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonObject

class FakeGeminiStream(private vararg val fixtures: String) : GeminiStream {
    val asked = mutableListOf<Pair<String, JsonObject>>()
    val turns = mutableListOf<GeminiTurn>()
    val calls = mutableListOf<String>()
    var warmUps = 0
        private set
    var countMs = 0L

    var warmUpStatus = NO_CONTENT

    override suspend fun warmUp(): Int {
        warmUps++
        return warmUpStatus
    }

    override fun startTurn(turn: GeminiTurn) {
        turns += turn
    }

    override suspend fun countTurn() {
        delay(countMs)
        calls += "count ${turns.lastOrNull()?.id}"
    }

    override fun events(model: String, body: JsonObject): Flow<JsonObject> = flow {
        val fixture = fixtures[minOf(asked.size, fixtures.lastIndex)]
        asked += model to body
        calls += "events $model"
        Fixtures.text(fixture).lines().mapNotNull(SseEvents::event).asFlow().collect { emit(it) }
    }

    private companion object {
        const val NO_CONTENT = 204
    }
}
