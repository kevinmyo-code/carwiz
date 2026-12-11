package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeAnswerer(
    private val clock: TestClock,
    private val reply: List<String>,
    private val warmUpMs: Long = 900,
    private val perPieceMs: Long = 300,
    private var timeouts: Int = 0,
) : Answerer {
    val asked = mutableListOf<String>()
    var askedAtMs: Long? = null
        private set
    var recalled: Recall? = null
        private set

    override suspend fun warmUp(recall: Recall) {
        delay(warmUpMs)
        recalled = recall
    }

    override fun answer(userText: String): Flow<String> = flow {
        asked += userText
        askedAtMs = clock.nowMs
        if (timeouts > 0) {
            timeouts--
            delay(MODEL_FIRST_TOKEN_TIMEOUT_MS)
            throw VendorTimeout(VendorWait.ModelFirstToken)
        }
        for (piece in reply) {
            delay(perPieceMs)
            emit(piece)
        }
    }
}
