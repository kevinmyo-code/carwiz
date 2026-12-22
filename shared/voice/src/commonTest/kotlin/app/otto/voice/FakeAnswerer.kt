package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeAnswerer(
    private val clock: TestClock,
    reply: List<String>,
    private val tone: Tone = Tone.Advisor,
    private val warmUpMs: Long = 900,
    perPieceMs: Long = 300,
    private var timeouts: Int = 0,
    private val refusal: Exception? = null,
    private val driveRefusal: Exception? = null,
    private val requested: () -> Unit = {},
    private val warmUpRefusal: Exception? = null,
    private val replies: List<List<TimedPiece>> = listOf(reply.map { TimedPiece(perPieceMs, it) }),
) : Answerer {
    val turns = mutableListOf<ModelMessage.FromUser>()
    val turnsAtMs = mutableListOf<Long>()
    var owesAppTurn = false
    var appTurnStopsAgain = false
    var owedChecks = 0
        private set
    val asked get() = turns.filterIsInstance<ModelMessage.UserSaid>().map { it.text }
    var askedAtMs: Long? = null
        private set
    override suspend fun warmUp() {
        delay(warmUpMs)
        warmUpRefusal?.let { throw it }
    }

    override suspend fun opening(): Opening = Opening.UserLeads(car = null)

    val said = mutableListOf<String>()

    override fun said(words: String) {
        said += words
    }

    var interruptions = 0
        private set

    override fun interrupted() {
        interruptions++
    }

    val heard = mutableListOf<Int>()

    override fun heard(turn: ModelMessage.FromUser, spokenChars: Int, heardChars: Int) {
        heard += spokenChars
    }

    override fun played(turn: ModelMessage.FromUser, heardChars: Int) = Unit

    override fun speculate(scope: CoroutineScope, guess: ModelMessage.UserSaid): Speculation? = null

    override fun answers(turn: ModelMessage.AppNoticed): Boolean {
        check(++owedChecks < OWED_CHECKS_BEFORE_SPIN) { "the owed check ran $owedChecks times" }
        return owesAppTurn
    }

    override fun answer(turn: ModelMessage.FromUser, speculation: Speculation?): Flow<ReplyText> = flow {
        turns += turn
        turnsAtMs += clock.nowMs
        val carriesTheConnect = turn !is ModelMessage.AppNoticed.Drive && !(appTurnStopsAgain && turn is ModelMessage.AppNoticed)
        if (carriesTheConnect) owesAppTurn = false
        requested()
        askedAtMs = clock.nowMs
        refusal?.let { throw it }
        if (turn is ModelMessage.AppNoticed.Drive) driveRefusal?.let { throw it }
        if (timeouts > 0) {
            timeouts--
            delay(MODEL_FIRST_TOKEN_TIMEOUT_MS)
            throw VendorTimeout(VendorWait.ModelFirstToken)
        }
        for (piece in replies[minOf(turns.lastIndex, replies.lastIndex)]) {
            delay(piece.afterMs)
            emit(ReplyText(piece.words, tone))
        }
    }

    private companion object {
        const val OWED_CHECKS_BEFORE_SPIN = 200
    }
}
