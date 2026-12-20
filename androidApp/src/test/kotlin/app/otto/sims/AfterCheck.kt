package app.otto.sims

import app.otto.garage.DiagnosisState
import app.otto.garage.SavedCar
import app.otto.model.DoneWhen
import app.otto.model.Engine
import app.otto.model.RepairKind
import app.otto.model.ServiceItem
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import kotlin.math.abs
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

sealed interface AfterCheck {
    fun failure(car: SavedCar, now: Instant): String?

    data class StoredCodes(val codes: Set<String>) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant) = codesFailure("stored", codes, car.scans.lastOrNull()?.reads?.stored)
    }

    data class PendingCodes(val codes: Set<String>) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant) = codesFailure("pending", codes, car.scans.lastOrNull()?.reads?.pending)
    }

    data class ScansAtLeast(val count: Int) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant) = "the garage holds ${car.scans.size} scans, not at least $count".takeIf { car.scans.size < count }
    }

    data class ServiceLogged(val item: ServiceItem, val miles: Int?, val monthsAgo: Int?) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant): String? {
            val entries = car.maintenance.entries.filter { it.listedItem == item }
            if (entries.isEmpty()) return "the log has no $item, it has ${car.maintenance.entries.map { it.work }.ifEmpty { "nothing" }}"
            val fits = entries.any { entry ->
                (miles == null || entry.mileage?.value == miles) && (monthsAgo == null || monthsBefore(entry.done, now) == monthsAgo)
            }
            return "the log has $item as ${entries.map { "${it.done} at ${it.mileage?.value} mi" }}, not ${monthsAgo?.let { "$it months ago " }.orEmpty()}at $miles mi".takeUnless { fits }
        }
    }

    data class ServiceNotKnown(val item: ServiceItem) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant) = "the log does not mark $item as not known".takeIf { item !in car.maintenance.notKnown }
    }

    data class ServiceCount(val count: Int) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant) =
            "the log holds ${car.maintenance.entries.size} entries, not $count".takeIf { car.maintenance.entries.size != count }
    }

    data class CodeClears(val count: Int) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant) = "the car holds ${car.clears.size} code clears, not $count".takeIf { car.clears.size != count }
    }

    data class EngineLiters(val liters: Double) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant): String? {
            val engine = car.details.engine
            return "the car's engine is $engine, not $liters L".takeUnless { engine is Engine.Combustion && abs(engine.liters - liters) < LITERS_SLACK }
        }
    }

    data class OdometerMiles(val miles: Int) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant): String? {
            val newest = car.odometers.newest?.miles?.value
            return "the newest odometer reading is $newest mi, not $miles mi".takeIf { newest != miles }
        }
    }

    data class FixLinked(val code: DtcCode, val kind: RepairKind) : AfterCheck {
        override fun failure(car: SavedCar, now: Instant): String? {
            val linked = car.diagnoses.any { code in it.codes && (it.state as? DiagnosisState.Linked)?.fix?.kind == kind }
            val diagnoses = car.diagnoses.map { diagnosis -> "${diagnosis.codes.joinToString { it.value }} ${diagnosis.state}" }
            return "the car links no ${kind.wire} fix to ${code.value}; its diagnoses are $diagnoses".takeUnless { linked }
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
