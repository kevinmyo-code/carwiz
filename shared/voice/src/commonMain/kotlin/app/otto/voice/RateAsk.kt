package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

val SHORTEST_RATED_CALL = 30.seconds
const val FEWEST_USER_LINES_TO_RATE = 2
val RATE_ASKED_FOR = 12.hours
val ONE_RATING_EVERY = 24.hours

enum class RateQuestion { HowItWent, WhatWentWrong }

data class RateAsk(val started: Instant, val question: RateQuestion)

fun PastCalls.rateAsk(now: Instant): RateAsk? {
    val calls = (this as? PastCalls.Kept)?.calls ?: return null
    val newest = calls.maxByOrNull { it.started } ?: return null
    val question = newest.openQuestion() ?: return null
    val ratedToday = calls.any { it.started != newest.started && it.rating != null && it.started > now - ONE_RATING_EVERY }
    return RateAsk(newest.started, question).takeIf { newest.worthRating(now) && !ratedToday }
}

private fun PastCall.openQuestion(): RateQuestion? = when (rating) {
    null -> RateQuestion.HowItWent
    CallRating.Bad(BadCallWhy.NotAsked) -> RateQuestion.WhatWentWrong
    else -> null
}

private fun PastCall.worthRating(now: Instant): Boolean =
    length >= SHORTEST_RATED_CALL && lines.count { it is PastLine.Said && it.who == Who.User } >= FEWEST_USER_LINES_TO_RATE && now - (started + length) <= RATE_ASKED_FOR
