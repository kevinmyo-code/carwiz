package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.otto.garage.CodesStart
import app.otto.garage.RepairTap
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.TakeStep
import app.otto.model.RepairWorked
import app.otto.model.Units
import app.otto.storage.CarPhoto

val noScan = ScanActions({}, {}, {}, {}, {})
val noPhotoPicked = CarPhotoActions({}, {}, {}, {})

fun carActions(
    photo: CarPhotoActions = noPhotoPicked,
    vin: VinActions = noVinTyped,
    sheet: BuildSheetActions = noSheetGiven,
    onRename: (String) -> Unit = {},
    onAsk: (TakeStep) -> Unit = {},
    onRepairAnswer: (RepairTap, RepairWorked) -> Unit = { _, _ -> },
    onCodes: (CodesStart) -> Unit = {},
    onNotMine: () -> Unit = {},
    onDelete: () -> Unit = {},
) = CarActions(photo, noScan, vin, sheet, onRename, onAsk, onRepairAnswer, onCodes, onNotMine, onDelete)

@Composable
fun OwnCarShown(
    car: SavedCar,
    modifier: Modifier = Modifier,
    picked: Boolean = true,
    openIssues: List<String> = emptyList(),
    photo: CarPhoto? = null,
    scan: ScanState = ScanState.Idle,
    callLive: Boolean = false,
    synced: Boolean = false,
    opens3d: Boolean = false,
    actions: CarActions = carActions(),
    onGo: (Route) -> Unit = {},
    asks: (@Composable () -> Unit)? = null,
) = CarDashboard(car, picked, openIssues, photo, Units.UsCustomary, scan, callLive, synced, opens3d, actions, onGo, modifier, asks)

val ownCarShown: OwnCarPage = { car, asks, body -> OwnCarShown(car, body, asks = asks) }
