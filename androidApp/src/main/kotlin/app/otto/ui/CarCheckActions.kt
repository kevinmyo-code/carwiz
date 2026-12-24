package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.otto.ble.DongleCompanion
import app.otto.model.CarId
import app.otto.voice.GuestReason
import app.otto.voice.check.CarChecker

class CarCheckActions(
    val onType: (String) -> Unit,
    val onReason: (GuestReason) -> Unit,
    val onLookUp: () -> Unit,
    val onLookUpAgain: () -> Unit,
    val onFixVin: () -> Unit,
    val onKeepVin: () -> Unit,
    val onReportsAgain: () -> Unit,
    val onStartOver: () -> Unit,
    val onOpenCar: (CarId) -> Unit,
    val onOpenAdapter: () -> Unit,
    val read: ScanActions,
)

@Composable
internal fun rememberCarCheckActions(checker: CarChecker, viewModel: GarageViewModel, companion: DongleCompanion, onGo: (Route) -> Unit): CarCheckActions {
    val read = rememberScanActions(checker::read, viewModel::pick, companion) {
        viewModel.dismissScan()
        checker.closeNotice()
    }
    return remember(checker, read) {
        CarCheckActions(
            onType = checker::type,
            onReason = checker::pick,
            onLookUp = checker::lookUp,
            onLookUpAgain = checker::lookUpAgain,
            onFixVin = checker::fixVin,
            onKeepVin = checker::keepVin,
            onReportsAgain = checker::askModelAgain,
            onStartOver = checker::startOver,
            onOpenCar = { onGo(Route.Car(it)) },
            onOpenAdapter = {
                checker.closeNotice()
                onGo(Route.Adapter())
            },
            read = read,
        )
    }
}
