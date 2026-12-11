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
) : LanguageModel {
    val asked = mutableListOf<ModelRequest>()
    var warmUps = 0
        private set
    var readyAtMs: Long? = null
        private set

    override suspend fun warmUp(recall: Recall) {
        warmUps++
        delay(warmUpMs)
        readyAtMs = clock.nowMs
    }

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        val round = rounds[asked.size % rounds.size]
        val waitMs = firstTokenMs[asked.size % firstTokenMs.size]
        asked += request
        delay(waitMs)
        round.forEachIndexed { index, event ->
            if (index > 0) delay(nextTokenMs)
            emit(event)
        }
    }
}
