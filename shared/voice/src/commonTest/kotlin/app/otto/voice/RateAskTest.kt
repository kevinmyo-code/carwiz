package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RateAskTest {
    private val now = today
    private val newest = aCallWorthRating(now - 1.hours)
    private val howItWent = RateAsk(newest.started, RateQuestion.HowItWent)

    private fun ended(ago: Duration) = newest.copy(started = now - ago - newest.length)

    private fun assertAsks(expected: Map<String, Pair<List<PastCall>, RateAsk?>>) {
        val asked = expected.mapValues { (_, case) -> PastCalls.Kept(case.first).rateAsk(now) }
        assertEquals(expected.mapValues { it.value.second }, asked)
    }

    @Test
    fun onlyALongEnoughCallWhereTheUserTalkedIsRated() = assertAsks(
        mapOf(
            "30 s long" to (listOf(newest.copy(length = 30.seconds)) to howItWent),
            "just under 30 s" to (listOf(newest.copy(length = 30.seconds - 1.milliseconds)) to null),
            "one line and a photo" to (listOf(newest.copy(lines = listOf(newest.lines.first(), PastLine.PhotoSent(9.seconds)))) to null),
            "Otto did the talking" to (listOf(newest.copy(lines = List(4) { PastLine.Said(Who.Otto, "Otto here.", it.seconds) })) to null),
            "a guest car" to (listOf(newest.copy(garageCar = PastCallCar.Guest)) to howItWent),
        ),
    )

    @Test
    fun aCallIsRatedForTwelveHoursAfterItEnds() {
        val lastChance = ended(12.hours)
        assertAsks(
            mapOf(
                "ended 12 h ago" to (listOf(lastChance) to RateAsk(lastChance.started, RateQuestion.HowItWent)),
                "ended just over 12 h ago" to (listOf(ended(12.hours + 1.milliseconds)) to null),
            ),
        )
    }

    @Test
    fun aRatingIsAskedForOnceAndAThumbsDownAsksWhyOnce() = assertAsks(
        mapOf(
            "no rating" to (listOf(newest) to howItWent),
            "good" to (listOf(newest.copy(rating = CallRating.Good)) to null),
            "skipped" to (listOf(newest.copy(rating = CallRating.Skipped)) to null),
            "bad, not asked why" to (listOf(newest.copy(rating = CallRating.Bad(BadCallWhy.NotAsked))) to RateAsk(newest.started, RateQuestion.WhatWentWrong)),
            "bad, would not say why" to (listOf(newest.copy(rating = CallRating.Bad(BadCallWhy.NotSaid))) to null),
            "bad, too slow" to (listOf(newest.copy(rating = CallRating.Bad(BadCallWhy.TooSlow))) to null),
        ),
    )

    @Test
    fun onlyTheNewestCallIsRated() {
        val short = aCallWorthRating(now - 5.minutes).copy(length = 4.seconds)
        assertAsks(
            mapOf(
                "newest first" to (listOf(newest, aCallWorthRating(now - 3.hours)) to howItWent),
                "newest last" to (listOf(aCallWorthRating(now - 3.hours), newest) to howItWent),
                "a short call since" to (listOf(short, newest) to null),
            ),
        )
    }

    @Test
    fun anotherCallRatedInTheLastDayEndsTheAskingForNow() {
        fun rated(ago: Duration, rating: CallRating) = listOf(newest, aCallWorthRating(now - ago, rating))
        assertAsks(
            mapOf(
                "good" to (rated(3.hours, CallRating.Good) to null),
                "skipped" to (rated(3.hours, CallRating.Skipped) to null),
                "bad, why still open" to (rated(3.hours, CallRating.Bad(BadCallWhy.NotAsked)) to null),
                "just under a day ago" to (rated(24.hours - 1.milliseconds, CallRating.Good) to null),
                "a day ago" to (rated(24.hours, CallRating.Good) to howItWent),
            ),
        )
    }

    @Test
    fun nothingIsAskedWithoutAReadableCall() {
        assertEquals(listOf(null, null, null), listOf(PastCalls.Loading, PastCalls.Unreadable, PastCalls.Kept(emptyList())).map { it.rateAsk(now) })
    }
}
