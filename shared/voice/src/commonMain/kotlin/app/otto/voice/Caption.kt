package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

object Caption {
    private val ottoHolds = 3_600.milliseconds
    private val userHolds = 2_400.milliseconds
    private val sentenceEnd = Regex("(?<=[.!?])\\s+")

    fun holds(who: TranscriptLine.Who): Duration = when (who) {
        TranscriptLine.Who.Otto -> ottoHolds
        TranscriptLine.Who.User -> userHolds
    }

    fun newestSentence(text: String): String = text.trim().split(sentenceEnd).lastOrNull { it.isNotBlank() }.orEmpty()
}
