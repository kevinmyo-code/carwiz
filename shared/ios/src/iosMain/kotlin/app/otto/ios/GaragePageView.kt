package app.otto.ios

import app.otto.garage.Garage
import app.otto.garage.GarageProblem
import app.otto.garage.Health
import app.otto.garage.HotCar
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.SelectedCar
import app.otto.garage.VinSource
import app.otto.garage.alertTemperature
import app.otto.garage.criticalGaps
import app.otto.garage.hasMistyped
import app.otto.garage.health
import app.otto.garage.lamp
import app.otto.garage.vinSource
import app.otto.model.CarId
import app.otto.model.CriticalGap
import app.otto.model.Units
import kotlin.time.Instant

class GaragePageView internal constructor(
    val cars: List<GarageCarView>,
    val home: HomeCarView,
    val callLive: Boolean,
    val link: LinkView?,
    val lamp: String,
    val heldKey: String?,
    val scan: ScanView,
    val foundCar: String?,
    val newCar: NewCarView?,
    val problems: List<GarageProblemView>,
    val notesNotCleared: Long?,
    val notSaved: Long?,
    val hot: HotCarView?,
    val otherCar: OtherCarView?,
)

class OtherCarView internal constructor(val carKey: String, val name: String)

class HotCarView internal constructor(val carKey: String, val coolant: String)

class GarageCarView internal constructor(
    internal val id: CarId,
    val name: String,
    val vin: String?,
    val vinFromCar: Boolean,
    val selected: Boolean,
    val health: HealthView,
    val missing: List<String>,
    val about: AboutCarView,
    val codes: CodesView?,
    val lastScan: LastScanView?,
    val timeline: HealthTimelineView?,
    val maintenance: MaintenanceView,
    val guides: List<RepairGuideView>,
    val take: TakeView,
    val repairTap: RepairTapView?,
    val build: BuildView?,
    val buildOffer: BuildOfferView?,
    val factoryOptions: List<FactoryOptionView>,
) {
    val key: String get() = id.value
}

sealed class HomeCarView

class HomeOwnCarView internal constructor(val car: GarageCarView) : HomeCarView()

object HomeAnotherCarView : HomeCarView()

object HomeNoCarView : HomeCarView()

sealed class HealthView

object HealthNotScannedView : HealthView()

class HealthClearView internal constructor(val scannedSeconds: Double) : HealthView()

class HealthNoMonitorsView internal constructor(val scannedSeconds: Double) : HealthView()

class HealthStillCheckingView internal constructor(val scannedSeconds: Double, val ready: Int, val supported: Int) : HealthView()

class HealthIncompleteView internal constructor(val scannedSeconds: Double) : HealthView()

class HealthTroubleView internal constructor(val scannedSeconds: Double, val engineLight: Boolean, val codes: Int) : HealthView()

sealed class LinkView(val adapter: String)

class LinkConnectingView internal constructor(adapter: String) : LinkView(adapter)

class LinkConnectedView internal constructor(adapter: String) : LinkView(adapter)

class LinkWaitingView internal constructor(adapter: String) : LinkView(adapter)

class LinkPausedView internal constructor(adapter: String) : LinkView(adapter)

class LinkAsleepView internal constructor(adapter: String) : LinkView(adapter)

class LinkLostView internal constructor(adapter: String, val problem: String) : LinkView(adapter)

sealed class ScanView

object ScanIdleView : ScanView()

class ScanSearchingView internal constructor(val adapters: List<FoundAdapterView>) : ScanView()

class ScanSeenView internal constructor(val adapters: List<FoundAdapterView>) : ScanView()

class ScanReadingView internal constructor(val adapter: String) : ScanView()

class ScanFailedView internal constructor(val problem: String) : ScanView()

class FoundAdapterView internal constructor(internal val adapter: NearbyAdapter) {
    val key: String get() = adapter.address
    val name: String? get() = adapter.name
}

class NewCarView internal constructor(val visit: Int, val vin: String?, val readAs: String?, val clashesWith: String?, val addIsMain: Boolean, val mayBeSaved: Boolean, val couldBe: List<CouldBeCarView>)

class CouldBeCarView internal constructor(internal val id: CarId, val name: String, val mistyped: Boolean, val main: Boolean) {
    val key: String get() = id.value
}

sealed class GarageProblemView

object GarageUnreadableView : GarageProblemView()

class VinNotReadView internal constructor(val carName: String, val savedText: String) : GarageProblemView()

class DetailsNotReadView internal constructor(val carName: String, val savedText: String) : GarageProblemView()

internal class GarageInputs(val garage: Garage, val link: LinkState, val held: NearbyAdapter?, val scan: ScanState, val problems: List<GarageProblem>)

internal class GarageNotices(val notesNotCleared: Long?, val notSaved: Long?, val hot: HotCar?, val otherCar: SavedCar?)

internal fun garagePage(inputs: GarageInputs, callLive: Boolean, notices: GarageNotices, openIssues: Map<CarId, List<String>>, now: Instant, units: Units): GaragePageView {
    val cars = inputs.garage.cars.map { carView(it, inputs.garage.selected == SelectedCar.Own(it.id), openIssues[it.id].orEmpty(), now, units) }
    return GaragePageView(
        cars = cars,
        home = homeCar(inputs.garage, cars),
        callLive = callLive,
        link = linkView(inputs.link),
        lamp = inputs.link.lamp.name,
        heldKey = inputs.held?.address,
        scan = scanView(inputs.scan),
        foundCar = (inputs.scan as? ScanState.Found)?.car?.value,
        newCar = (inputs.scan as? ScanState.NewCar)?.let(::newCarView),
        problems = inputs.problems.map(::problemView),
        notesNotCleared = notices.notesNotCleared,
        notSaved = notices.notSaved,
        hot = notices.hot?.let { HotCarView(it.car.value, alertTemperature(it.celsius, units)) },
        otherCar = notices.otherCar?.let { OtherCarView(it.id.value, it.name) },
    )
}

private fun newCarView(offer: ScanState.NewCar): NewCarView = NewCarView(
    offer.visit,
    offer.vin?.value,
    offer.readAs,
    offer.clashes?.name,
    offer.addIsMain,
    offer.mayBeSaved,
    offer.couldBe.map { CouldBeCarView(it.id, it.name, offer.vin?.let(it::hasMistyped) == true, main = it.id == offer.mainChoice?.id) },
)

private fun carView(car: SavedCar, selected: Boolean, openIssues: List<String>, now: Instant, units: Units): GarageCarView =
    GarageCarView(car.id, car.name, car.vin?.value, car.vinSource == VinSource.Car, selected, healthView(car.health()), car.criticalGaps(now).map(::gapKey), aboutCar(car, units, now), codesView(car, units), lastScanView(car), healthTimelineView(car, now), maintenanceView(car, units, now), repairGuides(car), takeView(car, openIssues, units, now), repairTapView(car, now), buildView(car), buildOfferView(car), optionViews(car.buildSheet?.options.orEmpty()))

private fun homeCar(garage: Garage, cars: List<GarageCarView>): HomeCarView = when (val picked = garage.selected) {
    is SelectedCar.AnotherCar -> HomeAnotherCarView
    is SelectedCar.Own -> cars.firstOrNull { it.id == picked.car }?.let(::HomeOwnCarView) ?: HomeNoCarView
    null -> HomeNoCarView
}

private fun healthView(health: Health): HealthView = when (health) {
    Health.NotScanned -> HealthNotScannedView
    is Health.Clear -> HealthClearView(epochSeconds(health.at))
    is Health.NoMonitors -> HealthNoMonitorsView(epochSeconds(health.at))
    is Health.StillChecking -> HealthStillCheckingView(epochSeconds(health.at), health.monitors.complete, health.monitors.supported)
    is Health.Incomplete -> HealthIncompleteView(epochSeconds(health.at))
    is Health.Trouble -> HealthTroubleView(epochSeconds(health.at), health.engineLightOn, health.activeCodes)
}

private fun gapKey(gap: CriticalGap): String = when (gap) {
    is CriticalGap.StaleOdometer -> "stale_odometer"
    is CriticalGap.Missing -> gap.detail.name.lowercase()
}

private fun linkView(link: LinkState): LinkView? = when (link) {
    LinkState.Idle -> null
    is LinkState.Connecting -> LinkConnectingView(link.adapter.label)
    is LinkState.Connected -> LinkConnectedView(link.adapter.label)
    is LinkState.Reconnecting -> LinkWaitingView(link.adapter.label)
    is LinkState.Paused -> LinkPausedView(link.adapter.label)
    is LinkState.Asleep -> LinkAsleepView(link.adapter.label)
    is LinkState.Lost -> LinkLostView(link.adapter.label, link.problem.name)
}

private fun scanView(scan: ScanState): ScanView = when (scan) {
    ScanState.Idle, is ScanState.Found, is ScanState.NewCar -> ScanIdleView
    is ScanState.Searching -> ScanSearchingView(scan.adapters.map(::FoundAdapterView))
    is ScanState.Seen -> ScanSeenView(scan.adapters.map(::FoundAdapterView))
    is ScanState.ReadingCar -> ScanReadingView(scan.adapter.label)
    is ScanState.Failed -> ScanFailedView(scan.problem.name)
}

private fun problemView(problem: GarageProblem): GarageProblemView = when (problem) {
    GarageProblem.Unreadable -> GarageUnreadableView
    is GarageProblem.VinNotRead -> VinNotReadView(problem.carName, problem.savedText)
    is GarageProblem.DetailsNotRead -> DetailsNotReadView(problem.carName, problem.savedText)
}
