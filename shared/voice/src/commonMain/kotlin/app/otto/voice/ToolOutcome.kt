package app.otto.voice

sealed interface ToolOutcome {
    val result: String

    data class Told(override val result: String, val cards: List<CallCard> = emptyList()) : ToolOutcome

    data class Saved(override val result: String, val save: CleanSave) : ToolOutcome

    sealed interface Spoken : ToolOutcome {
        val line: String
    }

    data class Apology(override val line: String, override val result: String = FAILED) : Spoken {
        private companion object {
            const val FAILED = "(no result: the tool failed, and the user was told so)"
        }
    }

    data class Offer(val ground: ConsultWhy) : Spoken {
        override val line: String get() = OttoBrief.DEEPER_LOOK_OFFER
        override val result: String get() = "(no result yet: a deeper look was offered to the user in the line below. Call this tool again on their next turn.)"
    }

    data class ClearAsk(val codes: List<String>) : Spoken {
        override val line: String get() = ClearWords.ask(codes)
        override val result: String get() = ClearWords.ASKED
    }

    data object HangUp : Spoken {
        override val line: String get() = AppControlWords.GOODBYE
        override val result: String get() = AppControlWords.HANGING_UP
    }

    data class ReadBack(val feedback: Feedback) : Spoken {
        override val line: String get() = feedback.readBack
        override val result: String get() = FeedbackOutcome.READ_BACK
    }
}
