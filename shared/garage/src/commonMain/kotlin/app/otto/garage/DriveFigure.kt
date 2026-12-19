package app.otto.garage

import app.otto.model.Units
import app.otto.model.rounded
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout

data class DriveFigure(val value: String, val unit: String)

fun readingName(pid: LivePid): String = pid.shortLabelIn(OxygenSensorLayout.Unknown).replaceFirstChar(Char::titlecase)

fun driveFigure(pid: LivePid, saeValue: Double, units: Units): DriveFigure {
    val shown = pid.unit.shownIn(units)
    return DriveFigure(shown.of(saeValue).rounded(shown.decimals, shown.signed), shown.symbol)
}
