package app.otto.ios

import app.otto.garage.SavedCar
import app.otto.garage.model3d.CarPaint
import app.otto.garage.model3d.CarSpot
import app.otto.garage.model3d.dueSpots
import app.otto.garage.model3d.readyCar
import app.otto.garage.partHistory
import app.otto.model.ServiceDue
import app.otto.model.Units
import kotlin.time.Instant

class Car3dView internal constructor(val file: String, val paint: CarPaintView, val paintPicked: Boolean, val photoInstead: Boolean, val due: List<String>)

class CarPaintView internal constructor(val id: String, val hex: String)

val carPaints: List<CarPaintView> = CarPaint.entries.map(::paintView)

class PartHistoryView internal constructor(val due: List<ServiceDueView>, val noRecord: List<String>, val done: List<ServiceEntryView>)

internal fun car3dView(car: SavedCar, now: Instant): Car3dView? = car.readyCar?.let { ready ->
    Car3dView(ready.file, paintView(car.paint ?: CarPaint.UntilPicked), paintPicked = car.paint != null, car.photoInstead, car.dueSpots(now).map(CarSpot::id))
}

private fun paintView(paint: CarPaint) = CarPaintView(paint.name, paint.hex)

internal fun partHistoryView(car: SavedCar, spot: CarSpot, now: Instant, units: Units): PartHistoryView {
    val history = car.partHistory(spot.part, now)
    return PartHistoryView(
        due = history.due.filterNot { it is ServiceDue.NoHistory }.mapNotNull { dueView(it, units) },
        noRecord = history.due.filterIsInstance<ServiceDue.NoHistory>().map { it.item.name },
        done = history.done.map { entryView(it, units) },
    )
}
