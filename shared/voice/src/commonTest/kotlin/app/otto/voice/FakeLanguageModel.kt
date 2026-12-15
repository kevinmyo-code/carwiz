package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeLanguageModel(
    private val clock: TestClock,
    private val rounds: List<List<ModelEvent>>,
    private val warmUpMs: Long = 900,
    private val firstTokenMs: List<Long> = listOf(350),
    private val nextTokenMs: Long = 0,
    private val failingRounds: Map<Int, Exception> = emptyMap(),
) : LanguageModel {
    val asked = mutableListOf<ModelRequest>()
    var warmUps = 0
        private set
    var readyAtMs: Long? = null
        private set

    override suspend fun warmUp(memory: Memory) {
        warmUps++
        delay(warmUpMs)
        readyAtMs = clock.nowMs
    }

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        val round = rounds[asked.size % rounds.size]
        val waitMs = firstTokenMs[asked.size % firstTokenMs.size]
        val failure = failingRounds[asked.size]
        asked += request
        delay(waitMs)
        if (failure != null) throw failure
        round.forEachIndexed { index, event ->
            if (index > 0) delay(nextTokenMs)
            emit(event)
        }
    }
}
