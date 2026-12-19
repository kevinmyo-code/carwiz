package app.otto.ios

import app.otto.garage.DriveTrend
import app.otto.garage.readingName
import kotlinx.datetime.number

class FrameTrendView internal constructor(
    val name: String,
    val fromYear: Int,
    val fromMonth: Int,
    val fromDay: Int,
    val line: List<ChartPointView>,
    val codeSet: Double?,
)

internal fun frameTrendView(trend: DriveTrend): FrameTrendView = FrameTrendView(
    readingName(trend.reading),
    trend.from.year,
    trend.from.month.number,
    trend.from.day,
    trend.line.map { ChartPointView(it.x, it.y) },
    trend.codeSet,
)
