package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlinx.datetime.LocalDate

data class LogbookForm(val day: LocalDate, val work: String, val mileage: String)

enum class LogbookField { Day, Work, Mileage }

sealed interface LogbookFormRead {
    data class Ready(val entry: ServiceEntry) : LogbookFormRead

    data class Wrong(val fields: Set<LogbookField>) : LogbookFormRead
}

fun LogbookForm.read(today: LocalDate, units: Units): LogbookFormRead =
    entry(ServiceWork.Described.of(work), DoneWhen.On(day).takeIf { day <= today }, typedMiles(units), EntrySource.App)

fun LogbookForm.edit(entry: ServiceEntry, start: LogbookForm, today: LocalDate, units: Units): LogbookFormRead = entry(
    work = if (work == start.work) entry.work else ServiceWork.Described.of(work),
    done = if (day == start.day) entry.done else DoneWhen.On(day).takeIf { day <= today },
    miles = if (mileage == start.mileage) Typed.Read(entry.mileage) else typedMiles(units),
    source = entry.source,
)

private sealed interface Typed {
    data class Read(val miles: Miles?) : Typed

    data object NotANumber : Typed
}

private fun LogbookForm.typedMiles(units: Units): Typed = when {
    mileage.isBlank() -> Typed.Read(null)
    else -> typedDistance(mileage)?.let(units.distance::toMiles)?.let { Typed.Read(it) } ?: Typed.NotANumber
}

private fun entry(work: ServiceWork?, done: DoneWhen?, miles: Typed, source: EntrySource): LogbookFormRead {
    val wrong = setOfNotNull(
        LogbookField.Day.takeIf { done == null },
        LogbookField.Work.takeIf { work == null },
        LogbookField.Mileage.takeIf { miles == Typed.NotANumber },
    )
    if (work == null || done == null || miles !is Typed.Read) return LogbookFormRead.Wrong(wrong)
    return LogbookFormRead.Ready(ServiceEntry(work, done, miles.miles, source))
}
