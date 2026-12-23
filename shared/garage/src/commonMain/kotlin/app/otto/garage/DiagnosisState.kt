package app.otto.garage

import app.otto.model.DriverAnswer
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.obd.DtcCode
import kotlin.time.Instant

sealed interface FixSource {
    val at: Instant

    data class Logged(val entry: ServiceEntry, val countedFrom: Instant? = null) : FixSource {
        override val at: Instant get() = countedFrom ?: entry.done.roughly
    }

    data class Told(override val at: Instant) : FixSource
}

data class Fix(val source: FixSource, val kind: RepairKind) {
    val at: Instant get() = source.at
}

enum class FixProof { Scan, Driver }

sealed interface DiagnosisState {
    data object Open : DiagnosisState

    sealed interface Linked : DiagnosisState {
        val fix: Fix
        val answer: DriverAnswer?
    }

    data class Fixed(override val fix: Fix, override val answer: DriverAnswer? = null, val asks: List<Instant> = emptyList()) : Linked {
        val driverSaysItWorked: Boolean get() = answer?.worked == RepairWorked.Yes
    }

    sealed interface Judged : Linked {
        val at: Instant
        val proof: FixProof
        val result: FixResult
    }

    data class Confirmed(
        override val fix: Fix,
        override val at: Instant,
        override val proof: FixProof,
        override val answer: DriverAnswer? = null,
        val monitorsFinished: Boolean = false,
    ) : Judged {
        init {
            require(proof == FixProof.Scan || !monitorsFinished) { "only a scan reads the monitors" }
        }

        override val result: FixResult get() = FixResult.Confirmed
    }

    data class Failed(
        override val fix: Fix,
        override val at: Instant,
        val codesBack: Set<DtcCode>,
        override val proof: FixProof,
        override val answer: DriverAnswer? = null,
        val scansStayClean: Boolean = false,
    ) : Judged {
        init {
            require(codesBack.isEmpty() == (proof == FixProof.Driver)) { "a scan names the codes that came back, and a driver names none" }
            require(proof == FixProof.Driver || !scansStayClean) { "scans that found the code did not stay clean of it" }
        }

        override val result: FixResult get() = FixResult.Failed
    }
}
