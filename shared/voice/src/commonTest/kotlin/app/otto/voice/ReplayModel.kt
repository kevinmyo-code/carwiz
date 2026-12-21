package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal class ReplayModel(private val clock: TestClock, turns: List<RecordedTurn>) : Answerer {
    private val replies = turns.mapNotNull { turn -> turn.reply?.let { turn.tag to it } }.toMap()
    private var answering = 0
    val asked = mutableListOf<Pair<Long, String>>()
    val writing: Boolean get() = answering > 0

    override suspend fun warmUp() = Unit

    override suspend fun opening(): Opening = Opening.UserLeads(car = null)

    override fun said(words: String) = Unit

    override fun speculate(scope: CoroutineScope, guess: ModelMessage.UserSaid): Speculation? = null

    override fun answers(turn: ModelMessage.AppNoticed): Boolean = false

    override fun interrupted() = Unit

    override fun heard(turn: ModelMessage.FromUser, spokenChars: Int, heardChars: Int) = Unit

    override fun played(turn: ModelMessage.FromUser, heardChars: Int) = Unit

    override fun answer(turn: ModelMessage.FromUser, speculation: Speculation?): Flow<ReplyText> = flow {
        val askedAtMs = clock.nowMs
        val words = checkNotNull(turn as? ModelMessage.UserSaid) { "a replayed call only asks spoken turns, not $turn" }.text
        asked += askedAtMs to words
        val reply = TurnTags.turnsIn(words).lastOrNull()?.let(replies::get) ?: return@flow
        answering++
        try {
            for ((afterAskMs, sentence) in reply.sentences) {
                delay(askedAtMs + afterAskMs - clock.nowMs)
                emit(ReplyText(sentence, Tone.Advisor))
            }
        } finally {
            answering--
        }
    }
}
