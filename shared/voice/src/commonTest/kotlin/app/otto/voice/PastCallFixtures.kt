package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

val today: Instant = Instant.parse("2026-12-12T09:00:00Z")

fun aCall(started: Instant, car: String? = "GTI", question: String = "Any codes?") = PastCall(
    started = started,
    car = car,
    length = 84.seconds,
    lines = listOf(
        PastLine.Said(Who.Otto, "Otto here.", 0.seconds),
        PastLine.Said(Who.User, question, 3.seconds),
        PastLine.PhotoSent(9.seconds),
        PastLine.Said(Who.Otto, "You have one code, P0420.", 12.seconds),
    ),
)
