package app.otto.ios

import app.otto.voice.check.ModelRecord

sealed class CheckReportsView(val cars: String)

class ReportsFoundView internal constructor(cars: String, val recalls: Int, val complaints: List<ComplaintsView>) : CheckReportsView(cars)

class ReportsLookingView internal constructor(cars: String, val car: String) : CheckReportsView(cars)

class ReportsNotListedView internal constructor(cars: String) : CheckReportsView(cars)

class ReportsFailedView internal constructor(cars: String) : CheckReportsView(cars)

class ComplaintsView internal constructor(val part: String, val count: Int)

internal fun checkReportsView(record: ModelRecord): CheckReportsView? = when (record) {
    ModelRecord.CarUnknown -> null
    is ModelRecord.Found -> ReportsFoundView(record.vehicle.several, record.recalls, record.complaints.map { ComplaintsView(it.part, it.complaints) })
    is ModelRecord.Looking -> ReportsLookingView(record.vehicle.several, record.vehicle.spoken)
    is ModelRecord.NotListed -> ReportsNotListedView(record.vehicle.several)
    is ModelRecord.Failed -> ReportsFailedView(record.vehicle.several)
}
