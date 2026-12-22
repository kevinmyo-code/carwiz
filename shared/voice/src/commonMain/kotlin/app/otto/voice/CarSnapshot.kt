package app.otto.voice

import app.otto.model.BuildFacts
import app.otto.model.Candidate
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.DecodeWarning
import app.otto.model.ExactCar
import app.otto.model.FactoryOption
import app.otto.model.OdometerReadings
import app.otto.model.ScanHistory
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.ServiceItem
import app.otto.model.known
import kotlin.time.Instant

sealed interface CarSnapshot {
    data object NoCar : CarSnapshot

    data class Guest(val guest: GuestCar) : CarSnapshot

    data class NotScanned(val car: String, val setup: CarSetup, val id: CarId, val called: String? = car) : CarSnapshot

    data class Scanned(
        val car: String,
        val at: Instant,
        val asOf: Instant,
        val codes: List<CarCode>?,
        val notRead: List<String>,
        val setup: CarSetup,
        val history: ScanHistory<CarCode>,
        val id: CarId,
        val savedFrame: SavedFrame? = null,
        val called: String? = car,
        val bmwCodes: BmwEngineCodes? = null,
        val monitors: SmogMonitors? = null,
    ) : CarSnapshot
}

internal val CarSnapshot.Scanned.codesSaid: String
    get() = ScanFacts.codesSaid(codes)

data class CarSetup(
    val details: CarDetails,
    val odometer: OdometerFacts?,
    val gaps: List<CriticalGap>,
    val notKnown: List<CriticalDetail> = emptyList(),
    val log: List<ServiceEntry> = emptyList(),
    val quickCheck: List<ServiceItem> = emptyList(),
    val candidates: List<Candidate> = emptyList(),
    val decodeWarnings: Set<DecodeWarning> = emptySet(),
    val quickCheckOfferDue: Boolean = true,
    val quickCheckAnsweredThisCall: Boolean = false,
    val vinDecodePending: Boolean = false,
    val lastClear: LastClear? = null,
    val due: List<ServiceDue> = emptyList(),
    val readFirst: List<CriticalDetail> = emptyList(),
    val intervals: Map<ServiceItem, ServiceInterval> = ServiceItem.entries.associateWith(ServiceIntervals::of),
    val openCodedDiagnoses: List<CallDiagnosis> = emptyList(),
    val repairToAsk: RepairDone? = null,
    val buildToTell: BuildFacts? = null,
    val factoryOptions: List<FactoryOption> = emptyList(),
) {
    val exact: ExactCar get() = ExactCar.of(details, candidates, decodeWarnings)
}

data class OdometerFacts(val readings: OdometerReadings, val asOf: Instant)

val CarSnapshot.name: String?
    get() = when (this) {
        CarSnapshot.NoCar -> null
        is CarSnapshot.Guest -> guest.spoken ?: guest.reason.said
        is CarSnapshot.NotScanned -> car
        is CarSnapshot.Scanned -> car
    }

val CarSnapshot.called: String?
    get() = when (this) {
        CarSnapshot.NoCar -> null
        is CarSnapshot.Guest -> null
        is CarSnapshot.NotScanned -> called
        is CarSnapshot.Scanned -> called
    }

val CarSnapshot.id: CarId?
    get() = when (this) {
        CarSnapshot.NoCar -> null
        is CarSnapshot.Guest -> null
        is CarSnapshot.NotScanned -> id
        is CarSnapshot.Scanned -> id
    }

val CarSnapshot.details: CarDetails
    get() = when (this) {
        CarSnapshot.NoCar -> CarDetails.None
        is CarSnapshot.Guest -> guest.details
        is CarSnapshot.NotScanned -> setup.details
        is CarSnapshot.Scanned -> setup.details
    }

internal val CarSnapshot.ownSetup: CarSetup?
    get() = when (this) {
        CarSnapshot.NoCar, is CarSnapshot.Guest -> null
        is CarSnapshot.NotScanned -> setup
        is CarSnapshot.Scanned -> setup
    }

internal val CarSnapshot.knownDetails: Set<CriticalDetail>
    get() = when (this) {
        CarSnapshot.NoCar, is CarSnapshot.Guest -> emptySet()
        is CarSnapshot.NotScanned -> setup.knownDetails
        is CarSnapshot.Scanned -> setup.knownDetails
    }

private val CarSetup.knownDetails: Set<CriticalDetail>
    get() = details.known() + setOfNotNull(CriticalDetail.Odometer.takeIf { freshOdometer })

private val CarSetup.freshOdometer: Boolean
    get() = odometer?.readings?.current != null && gaps.none { it.detail == CriticalDetail.Odometer }
