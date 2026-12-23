package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.DtcCode
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

data class LogbookForm(
    val day: LocalDate,
    val work: LogbookWork,
    val mileage: String,
    val cost: String,
    val doneBy: String,
    val note: String,
    val fix: FixPick? = null,
) {
    companion object {
        fun blank(today: LocalDate): LogbookForm = LogbookForm(today, LogbookWork.Written(""), "", "", "", "")

        fun serviceDone(item: ServiceItem, today: LocalDate, odometer: Miles?, units: Units): LogbookForm =
            LogbookForm(today, LogbookWork.Listed(item), mileageText(odometer, units), "", "", "")
    }
}

sealed interface LogbookWork {
    data class Written(val words: String) : LogbookWork

    data class Listed(val item: ServiceItem) : LogbookWork
}

fun mileageText(miles: Miles?, units: Units): String = miles?.let { units.distance.fromMiles(it).toString() }.orEmpty()

data class FixProblem(val codes: List<DtcCode>, val kinds: List<RepairKind>) {
    val code: DtcCode get() = codes.first()
    val shown: String get() = codes.joinToString { it.value }
}

val RepairKind.shown: String get() = said.replaceFirstChar(Char::uppercaseChar)

data class FixPick(val code: DtcCode, val kind: RepairKind?)

data class FixFor(val code: DtcCode, val kind: RepairKind)

fun SavedCar.fixProblems(): List<FixProblem> =
    openCodedDiagnoses.map { diagnosis -> FixProblem(diagnosis.codes.sortedBy { it.value }, (diagnosis.kinds + RepairKind.Other).distinct()) }

fun Garage.logService(id: CarId, entry: ServiceEntry, fix: FixFor?, now: Instant, zone: TimeZone): Garage =
    logService(id, entry, now, zone).run { if (fix == null) this else fixedBy(id, entry, fix, now, zone) }

fun Garage.editService(id: CarId, was: ServiceEntry, entry: ServiceEntry, fix: FixFor?, now: Instant, zone: TimeZone): Garage =
    editService(id, was, entry, now, zone).run { if (fix == null) this else fixedBy(id, entry, fix, now, zone) }

fun Garage.fixedBy(id: CarId, entry: ServiceEntry, fix: FixFor, now: Instant, zone: TimeZone): Garage {
    val car = car(id)?.takeIf { it.maintenance.placeOf(entry) != null } ?: return this
    val open = car.openDiagnosisOf(fix.code) ?: return this
    return fixed(id, fix.code, Fix(car.loggedFix(entry, open.codes, now, zone), fix.kind))
}

enum class LogbookField { Day, Work, Mileage, Cost, DoneBy, Note, Fix }

sealed interface LogbookFormRead {
    data class Ready(val entry: ServiceEntry, val fix: FixFor? = null) : LogbookFormRead

    data class Wrong(val fields: Set<LogbookField>) : LogbookFormRead
}

fun LogbookForm.read(today: LocalDate, units: Units): LogbookFormRead = entry(
    work = work.read(),
    done = DoneWhen.On(day).takeIf { day <= today },
    miles = typed(mileage) { miles(it, units) },
    cost = typed(cost, Money::typed),
    doneBy = typed(doneBy, DoneBy::of),
    note = typed(note, EntryNote::of),
    source = EntrySource.App,
).fixing(fix)

fun LogbookForm.edit(entry: ServiceEntry, start: LogbookForm, today: LocalDate, units: Units): LogbookFormRead = entry(
    work = if (work == start.work) entry.work else work.read(),
    done = if (day == start.day) entry.done else DoneWhen.On(day).takeIf { day <= today },
    miles = kept(mileage, start.mileage, entry.mileage) { miles(it, units) },
    cost = kept(cost, start.cost, entry.details.cost, Money::typed),
    doneBy = kept(doneBy, start.doneBy, entry.details.doneBy, DoneBy::of),
    note = kept(note, start.note, entry.details.note, EntryNote::of),
    source = entry.source,
).fixing(fix)

private fun LogbookFormRead.fixing(pick: FixPick?): LogbookFormRead {
    if (pick == null) return this
    val kind = pick.kind ?: return LogbookFormRead.Wrong((this as? LogbookFormRead.Wrong)?.fields.orEmpty() + LogbookField.Fix)
    return (this as? LogbookFormRead.Ready)?.copy(fix = FixFor(pick.code, kind)) ?: this
}

internal sealed interface Typed<out T> {
    data class Read<T>(val value: T?) : Typed<T>

    data object Wrong : Typed<Nothing>
}

internal fun <T> typed(text: String, parse: (String) -> T?): Typed<T> = when {
    text.isBlank() -> Typed.Read(null)
    else -> parse(text)?.let { Typed.Read(it) } ?: Typed.Wrong
}

private fun <T> kept(text: String, shown: String, value: T?, parse: (String) -> T?): Typed<T> =
    if (text == shown) Typed.Read(value) else typed(text, parse)

private fun LogbookWork.read(): ServiceWork? = when (this) {
    is LogbookWork.Written -> ServiceWork.Described.of(words)
    is LogbookWork.Listed -> ServiceWork.Listed(item)
}

private fun miles(text: String, units: Units): Miles? = typedDistance(text)?.let(units.distance::toMiles)

private fun entry(
    work: ServiceWork?,
    done: DoneWhen?,
    miles: Typed<Miles>,
    cost: Typed<Money>,
    doneBy: Typed<DoneBy>,
    note: Typed<EntryNote>,
    source: EntrySource,
): LogbookFormRead {
    val wrong = setOfNotNull(
        LogbookField.Day.takeIf { done == null },
        LogbookField.Work.takeIf { work == null },
        LogbookField.Mileage.takeIf { miles == Typed.Wrong },
        LogbookField.Cost.takeIf { cost == Typed.Wrong },
        LogbookField.DoneBy.takeIf { doneBy == Typed.Wrong },
        LogbookField.Note.takeIf { note == Typed.Wrong },
    )
    if (work == null || done == null || miles !is Typed.Read || cost !is Typed.Read || doneBy !is Typed.Read || note !is Typed.Read) {
        return LogbookFormRead.Wrong(wrong)
    }
    return LogbookFormRead.Ready(ServiceEntry(work, done, miles.value, source, EntryDetails(cost.value, doneBy.value, note.value)))
}
