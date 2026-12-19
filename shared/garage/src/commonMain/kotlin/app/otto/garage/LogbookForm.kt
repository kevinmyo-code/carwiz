package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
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

fun LogbookForm.read(today: LocalDate, units: Units): LogbookFormRead {
    val described = ServiceWork.Described.of(work)
    val miles = mileage.takeIf { it.isNotBlank() }?.let(::typedDistance)?.let(units.distance::toMiles)
    val wrong = setOfNotNull(
        LogbookField.Day.takeIf { day > today },
        LogbookField.Work.takeIf { described == null },
        LogbookField.Mileage.takeIf { mileage.isNotBlank() && miles == null },
    )
    if (described == null || wrong.isNotEmpty()) return LogbookFormRead.Wrong(wrong)
    return LogbookFormRead.Ready(ServiceEntry(described, DoneWhen.On(day), miles, EntrySource.App))
}
