package app.otto.ios

import app.otto.garage.AdapterPlace
import app.otto.garage.BoardStatus
import app.otto.garage.LiveBoard
import app.otto.garage.LiveRecorder
import app.otto.garage.LiveValue
import app.otto.garage.TracePoint
import app.otto.garage.ValueStats
import app.otto.obd.LivePid

class LiveBoardView internal constructor(private val board: LiveBoard) {
    val status: LiveStatusView = statusView(board.status)

    val windowMinutes: Int = LiveRecorder.KEEP_FOR.inWholeMinutes.toInt()

    fun focus(key: String?): LiveValueView? = board.focus(pid(key))?.let(::LiveValueView)

    fun others(key: String?): List<LiveValueView> = board.others(pid(key)).map(::LiveValueView)
}

sealed class LiveStatusView

object LiveStartingView : LiveStatusView()

object LiveNoAdapterView : LiveStatusView()

object LiveCarSilentView : LiveStatusView()

object LiveNothingSupportedView : LiveStatusView()

class LiveReadingView internal constructor(reading: BoardStatus.Reading) : LiveStatusView() {
    val values: Int = reading.values
    val isAnotherCar: Boolean = reading.place is AdapterPlace.AnotherCar
    val anotherCarName: String? = (reading.place as? AdapterPlace.GarageCar)?.car?.name
}

class LiveValueView internal constructor(value: LiveValue) {
    val key: String = value.pid.name
    val name: String = value.name
    val unit: String = value.unit
    val newest: String? = value.newest
    val stats: LiveStatsView? = value.stats?.let(::LiveStatsView)
    val trace: List<TracePointView> = value.trace.map(::TracePointView)
}

class LiveStatsView internal constructor(stats: ValueStats) {
    val low: String = stats.low
    val high: String = stats.high
    val average: String = stats.average
}

class TracePointView internal constructor(point: TracePoint) {
    val x: Double = point.x
    val y: Double? = point.y
}

private fun pid(key: String?): LivePid? = LivePid.entries.firstOrNull { it.name == key }

private fun statusView(status: BoardStatus): LiveStatusView = when (status) {
    BoardStatus.Starting -> LiveStartingView
    BoardStatus.NoAdapter -> LiveNoAdapterView
    BoardStatus.CarSilent -> LiveCarSilentView
    BoardStatus.NothingSupported -> LiveNothingSupportedView
    is BoardStatus.Reading -> LiveReadingView(status)
}
