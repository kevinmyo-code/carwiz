package app.otto.voice

import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

val callStart: Instant = Instant.parse("2026-12-12T09:00:00Z")

fun secondsIn(seconds: Int): Instant = callStart + seconds.seconds

fun engineSpeed(vararg rpm: Pair<Int, Double>) =
    LiveSeries("engine speed", "rpm", 0, rpm.map { (second, value) -> LivePoint.Value(secondsIn(second), value) })

fun coolant(vararg celsius: Pair<Int, Double>) =
    LiveSeries("coolant temperature", "°C", 0, celsius.map { (second, value) -> LivePoint.Value(secondsIn(second), value) })

val notOnThisCar = LiveState.Sampling(notSupported = listOf("fuel level", "mass air flow"))
