package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeLanguageModel(
    private val clock: TestClock,
    private val rounds: List<List<ModelEvent>>,
    private val warmUpMs: Long = 900,
    private val firstTokenMs: Long = 350,
) : LanguageModel {
    val asked = mutableListOf<List<ModelMessage>>()
    var readyAtMs: Long? = null
        private set

    override suspend fun warmUp(recall: Recall) {
        delay(warmUpMs)
        readyAtMs = clock.nowMs
    }

    override fun stream(conversation: List<ModelMessage>): Flow<ModelEvent> = flow {
        val round = rounds[asked.size % rounds.size]
        asked += conversation
        delay(firstTokenMs)
        round.forEach { emit(it) }
    }
}
