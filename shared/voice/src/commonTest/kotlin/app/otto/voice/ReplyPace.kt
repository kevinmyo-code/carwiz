package app.otto.voice

internal enum class ReplyStage { BeforeFirstToken, MidGeneration, BetweenSentences, AfterGeneration, AfterReplyFinished }

internal enum class ReplyPace(private val gapsMs: List<Long>, val audioMs: Long) {
    Standard(listOf(400, 300, 2_500, 300), audioMs = 1_000),
    SlowModel(listOf(1_500, 1_200, 2_500, 1_200), audioMs = 1_000),
    LongAudio(listOf(400, 300, 2_500, 300), audioMs = 3_000),
    ;

    val reply: List<TimedPiece> get() = gapsMs.zip(ANSWER) { gap, words -> TimedPiece(gap, words) }

    private val handedAtMs: List<Long> get() = gapsMs.runningReduce(Long::plus).map { ASKED_AT_MS + it }

    val audio: List<LongRange>
        get() = handedAtMs.fold(emptyList<LongRange>()) { spans, handed ->
            val start = maxOf(handed, spans.lastOrNull()?.last ?: 0L)
            spans + listOf(start..start + audioMs)
        }

    fun startOf(stage: ReplyStage): Long? = when (stage) {
        ReplyStage.BeforeFirstToken -> ASKED_AT_MS + gapsMs.first() / 2
        ReplyStage.MidGeneration -> audio.indices.drop(1).firstNotNullOfOrNull { next -> between(audio[next - 1].first, minOf(audio[next - 1].last, handedAtMs[next])) }
        ReplyStage.BetweenSentences -> audio.indices.drop(1).firstNotNullOfOrNull { next -> between(audio[next - 1].last, handedAtMs[next]) }
        ReplyStage.AfterGeneration -> between(handedAtMs.last(), audio[audio.lastIndex - 1].last)
        ReplyStage.AfterReplyFinished -> audio.last().last + SETTLED_MS
    }

    private fun between(fromMs: Long, toMs: Long): Long? = (fromMs + toMs).div(2).takeIf { toMs > fromMs }

    companion object {
        const val QUESTION = "Any codes on my car?"
        const val ASKED_AT_MS = 2_200L
        val ANSWER = listOf("One code is stored.", " It is P0420.", " That is the catalyst.", " It is safe to drive.")
        val FIRST_TURN = 1_000L..2_000L
        private const val SETTLED_MS = 600L
    }
}
