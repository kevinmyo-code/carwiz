package app.otto.voice

import kotlin.time.ComparableTimeMark
import kotlin.time.Duration

sealed interface LivePoint {
    val at: ComparableTimeMark

    data class Value(override val at: ComparableTimeMark, val value: Double) : LivePoint

    data class Failed(override val at: ComparableTimeMark, val reason: String) : LivePoint
}

data class LiveSeries(
    val name: String,
    val unit: String,
    val decimals: Int,
    val points: List<LivePoint>,
    val signed: Boolean = false,
    val judged: JudgedReading? = null,
)

data class JudgedReading(val meaning: GaugeMeaning, val value: Double, val averaged: Boolean = false)

sealed interface LiveState {
    data object Starting : LiveState

    data object NoAdapter : LiveState

    data object Guest : LiveState

    data class InAnotherCar(val reads: AdapterReads.AnotherCar) : LiveState

    data class CarSilent(val reason: String) : LiveState

    data object NothingSupported : LiveState

    data class Sampling(val notSupported: List<String>) : LiveState
}

internal val LiveState.namesNotSupported: List<String> get() = (this as? LiveState.Sampling)?.notSupported.orEmpty()

data class LiveWindow(val at: ComparableTimeMark, val state: LiveState, val series: List<LiveSeries>, val sweepTook: Duration = Duration.ZERO)
