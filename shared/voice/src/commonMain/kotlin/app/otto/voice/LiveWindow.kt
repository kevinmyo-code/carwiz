package app.otto.voice

import kotlin.time.Instant

sealed interface LivePoint {
    val at: Instant

    data class Value(override val at: Instant, val value: Double) : LivePoint

    data class Failed(override val at: Instant, val reason: String) : LivePoint
}

data class LiveSeries(val name: String, val unit: String, val decimals: Int, val points: List<LivePoint>)

sealed interface LiveState {
    data object Starting : LiveState

    data object NoAdapter : LiveState

    data class CarSilent(val reason: String) : LiveState

    data object NothingSupported : LiveState

    data class Sampling(val notSupported: List<String>) : LiveState
}

data class LiveWindow(val at: Instant, val state: LiveState, val series: List<LiveSeries>)
