package app.otto.ui

import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

fun pastCall(
    car: String? = "Mum's Corolla",
    question: String = "The engine light came on.",
    length: Duration = 4.minutes + 12.seconds,
    started: Instant = Instant.parse("2026-12-12T09:00:00Z"),
) = PastCall(
    started = started,
    car = car,
    length = length,
    lines = listOf(
        PastLine.Said(Who.Otto, "Otto here.", 0.seconds),
        PastLine.Said(Who.User, question, 3.seconds),
        PastLine.PhotoSent(41.seconds),
        PastLine.Said(Who.Otto, "I see P0420. That is the catalyst.", 72.seconds),
    ),
)
