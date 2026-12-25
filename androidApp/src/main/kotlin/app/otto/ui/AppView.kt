package app.otto.ui

import app.otto.cartools.callAsk
import app.otto.garage.CodesStart
import app.otto.garage.Garage
import app.otto.garage.HotCar
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.TakeStep
import app.otto.garage.Taking
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.settings.Appearance
import app.otto.storage.CarPhoto
import app.otto.voice.CallAsk
import app.otto.voice.OttoVoice
import app.otto.voice.PastCalls
import app.otto.voice.RateAsk

class AppModels(
    val garage: GarageViewModel,
    val calls: CallViewModel,
    val history: PastCallsViewModel,
    val memory: MemoryViewModel,
    val account: AccountViewModel,
    val deleteData: DeleteDataViewModel,
    val deleteUploads: DeleteUploadsViewModel,
    val reportIssue: ReportIssueViewModel,
    val driveHistory: DriveHistoryViewModel,
    val handover: HandoverViewModel,
    val checks: OwnCarCheckPages,
)

data class AppChoices(
    val units: Units,
    val appearance: Appearance,
    val voice: OttoVoice,
    val voices: List<OttoVoice>,
    val helpImprove: Boolean,
    val recallAlerts: Boolean,
    val carAlerts: Boolean,
    val remembers: Boolean,
)

class AppChoose(
    val appearance: (Appearance) -> Unit,
    val voice: (OttoVoice) -> Unit,
    val helpImprove: (Boolean) -> Unit,
    val recallAlerts: (Boolean) -> Unit,
    val carAlerts: (Boolean) -> Unit,
    val remembers: (Boolean) -> Unit,
)

data class AppView(
    val route: Route,
    val garage: Garage,
    val home: HomeCar,
    val notMine: HomeCar.Another?,
    val choices: AppChoices,
    val callLive: Boolean,
    val scan: ScanState,
    val link: LinkState,
    val held: NearbyAdapter?,
    val hotCar: HotCar?,
    val otherCar: SavedCar?,
    val photos: Map<CarId, CarPhoto>,
    val openIssues: Map<CarId, List<String>>,
    val pastCalls: PastCalls,
    val rateAsk: RateAsk?,
    val account: AccountView,
    val deleteData: DeleteData,
    val deleteUploads: DeleteUploads,
    val codesStart: CodesStart?,
    val taking: Taking?,
) {
    val synced: Boolean get() = account.sync.sharesWithAccount
}

class AppActions(
    val onGo: (Route) -> Unit,
    val onCall: () -> Unit,
    val onChat: () -> Unit,
    val onCallAbout: (CarId) -> Unit,
    val onAskAbout: (CarId, CallAsk?) -> Unit,
    val onCodes: (CarId, CodesStart) -> Unit,
    val onCodesStarted: () -> Unit,
    val onNotMine: () -> Unit,
    val onHomeShown: () -> Unit,
    val onShareLog: () -> Unit,
    val scan: ScanActions,
    val adapter: ScanActions,
    val check: CarCheckActions,
    val choose: AppChoose,
) {
    fun ask(car: CarId, step: TakeStep) = onAskAbout(car, step.callAsk())
}
