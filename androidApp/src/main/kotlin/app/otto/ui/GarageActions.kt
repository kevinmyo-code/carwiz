package app.otto.ui

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.otto.background.notificationPermissions
import app.otto.ble.DongleCompanion
import app.otto.ble.bluetoothPermissions
import app.otto.garage.Garage
import app.otto.garage.ScanProblem
import app.otto.garage.checkBuildSheet
import app.otto.garage.readTypedVin
import app.otto.model.CarId

@Composable
internal fun rememberCarPhotoActions(viewModel: GarageViewModel, car: CarId): CarPhotoActions = remember(viewModel, car) {
    CarPhotoActions(
        onChosen = { viewModel.savePhoto(car, it) },
        onRemove = { viewModel.removePhoto(car) },
        onNoPhotoApp = { viewModel.photoFailed(CarPhotoTrouble.NoPhotoApp) },
        onCameraRefused = { viewModel.photoFailed(CarPhotoTrouble.CameraRefused) },
    )
}

internal fun vinActions(viewModel: GarageViewModel, garage: Garage, car: CarId) =
    VinActions(read = { garage.readTypedVin(car, it) }, onType = { viewModel.typeVin(car, it) })

internal fun buildSheetActions(viewModel: GarageViewModel, garage: Garage, car: CarId, synced: Boolean) = BuildSheetActions(
    synced,
    check = { garage.checkBuildSheet(car, it) },
    onSave = { viewModel.saveBuildSheet(car, it) },
    onRemove = { viewModel.removeBuildSheet(car) },
)

@Composable
internal fun rememberLogbookActions(viewModel: GarageViewModel, car: CarId): LogbookActions = remember(viewModel, car) {
    LogbookActions(
        onLog = { viewModel.logService(car, it.entry, it.fix) },
        onEdit = { was, entry -> viewModel.editService(car, was, entry) },
        onDelete = { viewModel.deleteService(car, it) },
        onIntervals = { viewModel.setIntervals(car, it) },
        onOdometer = { viewModel.saveOdometer(car, it) },
    )
}

@Composable
internal fun rememberScanActions(viewModel: GarageViewModel, target: CarId?, companion: DongleCompanion): ScanActions {
    val context = LocalContext.current
    val pick = rememberCompanionFirst(companion, viewModel::pick)
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.search(target)
    }
    val turnOnBluetooth = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.search(target)
    }
    return remember(viewModel, target, askPermission, turnOnBluetooth, pick) {
        val start = {
            val missing = context.missing(bluetoothPermissions() + notificationPermissions())
            if (missing.isEmpty()) viewModel.search(target) else askPermission.launch(missing.toTypedArray())
        }
        ScanActions(
            onStart = start,
            onPick = pick,
            onFix = { problem ->
                when (problem) {
                    ScanProblem.NotAllowed -> askPermission.launch(bluetoothPermissions().toTypedArray())
                    ScanProblem.BluetoothOff -> turnOnBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                    ScanProblem.LocationOff -> context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    else -> start()
                }
            },
            onOpenAppSettings = context::openAppSettings,
            onDismiss = viewModel::dismissScan,
        )
    }
}

internal fun Context.missing(permissions: List<String>): List<String> =
    permissions.filterNot { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
