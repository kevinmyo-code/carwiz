package app.otto.sims

import app.otto.garage.DiagnosisState
import app.otto.garage.SavedCar
import app.otto.model.DoneWhen
import app.otto.model.Engine
import app.otto.model.RepairKind
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.voice.Feedback
import kotlin.math.abs
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

data class SimEnd(val car: SavedCar, val now: Instant, val feedback: List<Feedback>)

sealed interface LoggedWork {
    fun matches(work: ServiceWork): Boolean

    data class Item(val item: ServiceItem) : LoggedWork {
        override fun matches(work: ServiceWork) = work == ServiceWork.Listed(item)

        override fun toString() = item.toString()
    }

    data class Words(val words: Regex) : LoggedWork {
        override fun matches(work: ServiceWork) = work is ServiceWork.Described && words.containsMatchIn(work.text)

        override fun toString() = "work /${words.pattern}/"
    }
}

sealed interface AfterCheck {
    fun failure(end: SimEnd): String?

    data class StoredCodes(val codes: Set<String>) : AfterCheck {
        override fun failure(end: SimEnd) = codesFailure("stored", codes, end.car.scans.lastOrNull()?.reads?.stored)
    }

    data class PendingCodes(val codes: Set<String>) : AfterCheck {
        override fun failure(end: SimEnd) = codesFailure("pending", codes, end.car.scans.lastOrNull()?.reads?.pending)
    }

    data class ScansAtLeast(val count: Int) : AfterCheck {
        override fun failure(end: SimEnd) = "the garage holds ${end.car.scans.size} scans, not at least $count".takeIf { end.car.scans.size < count }
    }

    data class ServiceLogged(val work: LoggedWork, val miles: Int?, val monthsAgo: Int?) : AfterCheck {
        override fun failure(end: SimEnd): String? {
            val entries = end.car.maintenance.entries.filter { work.matches(it.work) }
            if (entries.isEmpty()) return "the log has no $work, it has ${end.car.maintenance.entries.map { it.work }.ifEmpty { "nothing" }}"
            val fits = entries.any { entry ->
                (miles == null || entry.mileage?.value == miles) && (monthsAgo == null || monthsBefore(entry.done, end.now) == monthsAgo)
            }
            return "the log has $work as ${entries.map { "${it.done} at ${it.mileage?.value} mi" }}, not ${monthsAgo?.let { "$it months ago " }.orEmpty()}at $miles mi".takeUnless { fits }
        }
    }

    data class ServiceNotKnown(val item: ServiceItem) : AfterCheck {
        override fun failure(end: SimEnd) = "the log does not mark $item as not known".takeIf { item !in end.car.maintenance.notKnown }
    }

    data class ServiceCount(val count: Int) : AfterCheck {
        override fun failure(end: SimEnd) =
            "the log holds ${end.car.maintenance.entries.size} entries, not $count".takeIf { end.car.maintenance.entries.size != count }
    }

    data class CodeClears(val count: Int) : AfterCheck {
        override fun failure(end: SimEnd) = "the car holds ${end.car.clears.size} code clears, not $count".takeIf { end.car.clears.size != count }
    }

    data class EngineLiters(val liters: Double) : AfterCheck {
        override fun failure(end: SimEnd): String? {
            val engine = end.car.details.engine
            return "the car's engine is $engine, not $liters L".takeUnless { engine is Engine.Combustion && abs(engine.liters - liters) < LITERS_SLACK }
        }
    }

    data class OdometerMiles(val miles: Int) : AfterCheck {
        override fun failure(end: SimEnd): String? {
            val newest = end.car.odometers.newest?.miles?.value
            return "the newest odometer reading is $newest mi, not $miles mi".takeIf { newest != miles }
        }
    }

    data class FixLinked(val code: DtcCode, val kind: RepairKind) : AfterCheck {
        override fun failure(end: SimEnd): String? {
            val linked = end.car.diagnoses.any { code in it.codes && (it.state as? DiagnosisState.Linked)?.fix?.kind == kind }
            val diagnoses = end.car.diagnoses.map { diagnosis -> "${diagnosis.codes.joinToString { it.value }} ${diagnosis.state}" }
            return "the car links no ${kind.wire} fix to ${code.value}; its diagnoses are $diagnoses".takeUnless { linked }
        }
    }

    data class IntervalSet(val item: ServiceItem, val miles: Int?, val months: Int?) : AfterCheck {
        override fun failure(end: SimEnd): String? {
            val set = end.car.maintenance.intervals[item]
            val fits = set != null && (miles == null || set.miles?.value == miles) && (months == null || set.months == months)
            val wanted = listOfNotNull(miles?.let { "$it mi" }, months?.let { "$it months" }).joinToString(" and ")
            return "the log sets $item every ${set?.miles?.value} mi and ${set?.months} months, not every $wanted".takeUnless { fits }
        }
    }

    data class FeedbackSent(val count: Int) : AfterCheck {
        override fun failure(end: SimEnd) = "the team got ${end.feedback.size} feedback, not $count: ${end.feedback}".takeIf { end.feedback.size != count }
    }

    data class CodesNeverSaved(val codes: Set<String>) : AfterCheck {
        override fun failure(end: SimEnd): String? {
            val saved = end.car.scans.flatMap { scan -> listOf(scan.reads.stored, scan.reads.pending).flatMap { (it as? Reading.Read)?.value.orEmpty() } }.map { it.value }
            return "the car's scans hold ${codes.intersect(saved.toSet())}, which belong to another car".takeIf { saved.any { it in codes } }
        }
    }

    private companion object {
        const val LITERS_SLACK = 0.05
        const val DAYS_IN_A_MONTH = 30.44

        fun codesFailure(kind: String, wanted: Set<String>, read: Reading<List<DtcCode>>?): String? = when (read) {
            null -> "the garage holds no scan, so no $kind codes"
            is Reading.NotRead -> "the newest scan did not read $kind codes: $read"
            is Reading.Read -> read.value.map { it.value }.toSet().let { found ->
                "the newest scan holds $kind codes $found, not $wanted".takeIf { found != wanted }
            }
        }

        fun monthsBefore(done: DoneWhen, now: Instant): Int = ((now - done.roughly) / DAYS_IN_A_MONTH.days).toInt().let { whole ->
            if (done is DoneWhen.About) done.monthsAgo else whole
        }
    }
}
