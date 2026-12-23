package app.otto.voice

internal sealed interface Outcome {
    data class AnswersNewQuestion(val cutAtMs: Long, val question: String) : Outcome

    data object ResumesRest : Outcome

    data object NeverStops : Outcome
}

internal class InterruptionPlan(
    val speech: List<LongRange> = emptyList(),
    val heard: List<String> = emptyList(),
    val interims: List<Pair<Long, String>> = emptyList(),
    val typedAtMs: Long? = null,
    val held: LongRange? = null,
    val speechToTextDrops: Boolean = false,
    val expected: Outcome,
) {
    val silentDuring: List<LongRange> get() = speech.map { it.first + OnsetTurns.TALKED_OVER_MS..it.last }.filterNot(LongRange::isEmpty) + listOfNotNull(held)
}

internal enum class Interruption {
    Words {
        override fun at(ms: Long) = InterruptionPlan(
            speech = listOf(ms..ms + WORDS_MS),
            heard = listOf(FOLLOW_UP),
            interims = listOf(ms + INTERIM_MS to "Wait"),
            expected = Outcome.AnswersNewQuestion(ms + OnsetTurns.TALKED_OVER_MS, FOLLOW_UP),
        )
    },
    Cough {
        override fun at(ms: Long) = InterruptionPlan(speech = listOf(ms..ms + COUGH_MS), heard = listOf(""), expected = Outcome.ResumesRest)
    },
    TwoCoughs {
        override fun at(ms: Long) = InterruptionPlan(
            speech = listOf(ms..ms + COUGH_MS, ms + NEXT_MS..ms + NEXT_MS + COUGH_MS),
            heard = listOf("", ""),
            expected = Outcome.ResumesRest,
        )
    },
    CoughThenWords {
        override fun at(ms: Long) = InterruptionPlan(
            speech = listOf(ms..ms + COUGH_MS, ms + NEXT_MS..ms + NEXT_MS + WORDS_MS),
            heard = listOf("", FOLLOW_UP),
            interims = listOf(ms + NEXT_MS + INTERIM_MS to "Wait"),
            expected = Outcome.AnswersNewQuestion(ms + NEXT_MS + OnsetTurns.TALKED_OVER_MS, FOLLOW_UP),
        )
    },
    ShortNod {
        override fun at(ms: Long) = InterruptionPlan(speech = listOf(ms..ms + SHORT_NOD_MS), heard = listOf("Yeah."), expected = Outcome.NeverStops)
    },
    LongNod {
        override fun at(ms: Long) = InterruptionPlan(
            speech = listOf(ms..ms + WORDS_MS),
            heard = listOf("Yeah, that makes sense."),
            interims = listOf(ms + INTERIM_MS to "Yeah, that"),
            expected = Outcome.ResumesRest,
        )
    },
    Typed {
        override fun at(ms: Long) = InterruptionPlan(typedAtMs = ms, expected = Outcome.AnswersNewQuestion(ms, FOLLOW_UP))
    },
    Hold {
        override fun at(ms: Long) = InterruptionPlan(held = ms..ms + HELD_MS, expected = Outcome.ResumesRest)
    },
    SpeechToTextDrop {
        override fun at(ms: Long) = InterruptionPlan(
            speech = listOf(ms..ms + WORDS_MS),
            interims = listOf(ms + INTERIM_MS to "Wait"),
            speechToTextDrops = true,
            expected = Outcome.AnswersNewQuestion(ms + OnsetTurns.TALKED_OVER_MS, "Wait"),
        )
    },
    ;

    abstract fun at(ms: Long): InterruptionPlan

    companion object {
        val NODS = listOf(ShortNod, LongNod)
        const val FOLLOW_UP = "Wait, is it safe?"
        val FOLLOW_UP_ANSWER = listOf(TimedPiece(300, "Yes."), TimedPiece(300, " Drive on."))
        private const val WORDS_MS = 800L
        private const val COUGH_MS = 600L
        private const val SHORT_NOD_MS = 200L
        private const val INTERIM_MS = 300L
        private const val NEXT_MS = 1_200L
        private const val HELD_MS = 1_500L
    }
}
