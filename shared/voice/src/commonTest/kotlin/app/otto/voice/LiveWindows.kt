package app.otto.voice

import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

val callStart: ComparableTimeMark = TestTimeSource().markNow()

fun secondsIn(seconds: Int): ComparableTimeMark = callStart + seconds.seconds

fun engineSpeed(vararg rpm: Pair<Int, Double>) =
    LiveSeries("engine speed", "rpm", 0, rpm.map { (second, value) -> LivePoint.Value(secondsIn(second), value) })

fun coolant(vararg celsius: Pair<Int, Double>) =
    LiveSeries("coolant temperature", "°C", 0, celsius.map { (second, value) -> LivePoint.Value(secondsIn(second), value) })

val notOnThisCar = LiveState.Sampling(notSupported = listOf("fuel level", "mass air flow"))

fun LiveWindow.note(said: String? = null, before: List<ModelMessage> = emptyList()): LiveBlock = LiveBlock.of(this, said, before)
