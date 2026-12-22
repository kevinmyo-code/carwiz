package app.otto.cartools

import app.otto.garage.ScanProblem
import app.otto.voice.SetupStop

sealed interface ReadTrouble {
    data class Problem(val problem: ScanProblem) : ReadTrouble

    data object NoneNamedLikeAnAdapter : ReadTrouble

    data object DidNotFinish : ReadTrouble
}

val SetupStop.trouble: ReadTrouble
    get() = when (this) {
        SetupStop.PermissionMissing, SetupStop.PermissionInAndroidSettings, SetupStop.PermissionInIphoneSettings -> ReadTrouble.Problem(ScanProblem.NotAllowed)
        SetupStop.BluetoothOff -> ReadTrouble.Problem(ScanProblem.BluetoothOff)
        SetupStop.LocationOff -> ReadTrouble.Problem(ScanProblem.LocationOff)
        SetupStop.NoAdapterFound -> ReadTrouble.Problem(ScanProblem.NoAdapterFound)
        SetupStop.CouldNotConnect -> ReadTrouble.Problem(ScanProblem.CouldNotConnect)
        SetupStop.NotAnAdapter -> ReadTrouble.Problem(ScanProblem.NotAnAdapter)
        SetupStop.AdapterSilent -> ReadTrouble.Problem(ScanProblem.AdapterSilent)
        SetupStop.CarSilent -> ReadTrouble.Problem(ScanProblem.NoCar)
        SetupStop.NewStandard -> ReadTrouble.Problem(ScanProblem.NewStandard)
        SetupStop.LinkLost -> ReadTrouble.Problem(ScanProblem.LinkLost)
        SetupStop.Paused -> ReadTrouble.Problem(ScanProblem.Paused)
        SetupStop.NoneNamedLikeAnAdapter -> ReadTrouble.NoneNamedLikeAnAdapter
        SetupStop.NoAdapterLinkOnThisPhone, SetupStop.CodesNotRead, SetupStop.SearchReplaced, SetupStop.PickedInTheApp, SetupStop.SearchDismissed -> ReadTrouble.DidNotFinish
    }
