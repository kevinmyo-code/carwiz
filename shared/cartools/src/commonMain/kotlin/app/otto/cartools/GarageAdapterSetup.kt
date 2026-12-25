package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.GuidedStage
import app.otto.garage.GuidedStep
import app.otto.garage.SavedCar
import app.otto.garage.ScanProblem
import app.otto.garage.SearchCut
import app.otto.voice.AdapterSetup
import app.otto.voice.PhoneKind
import app.otto.voice.SetupResult
import app.otto.voice.SetupStage
import app.otto.voice.SetupStop
import kotlin.time.Duration

class GarageAdapterSetup(
    private val bluetooth: BluetoothRequest,
    private val phone: PhoneKind,
    private val garage: () -> Garage?,
    private val guided: suspend (within: Duration) -> GuidedStep,
) : AdapterSetup {
    override suspend fun connect(): SetupResult = resultOf(guided(READ_WITHIN))

    fun resultOf(step: GuidedStep): SetupResult = when (step) {
        is GuidedStep.FirstRead -> connected(step, garage()?.car(step.car))
        is GuidedStep.NeedsName -> SetupResult.NeedsName(step.adapter?.name, step.codes?.map { carCode(it.code, null) }, step.found?.let(::unknownCar))
        is GuidedStep.CodesNotRead -> SetupResult.Stopped(SetupStop.CodesNotRead)
        is GuidedStep.NoneLikely -> SetupResult.Stopped(SetupStop.NoneNamedLikeAnAdapter)
        is GuidedStep.Stopped -> SetupResult.Stopped(stopFor(step.problem))
        is GuidedStep.CutShort -> SetupResult.Stopped(stopFor(step.by))
        is GuidedStep.StillTrying -> SetupResult.StillTrying(stageFor(step.stage))
        is GuidedStep.OwnCar, is GuidedStep.LastInOwnCar, is GuidedStep.Looked -> error("connect reads the user's own car, never a guest car")
    }

    private fun connected(step: GuidedStep.FirstRead, car: SavedCar?): SetupResult.Connected =
        SetupResult.Connected(step.adapter.name, step.codes.map { carCode(it.code, car?.details?.make) }, switchedTo = car?.name?.takeIf { step.switchedCar })

    private fun stopFor(problem: ScanProblem): SetupStop = when (problem) {
        ScanProblem.NotAllowed -> permissionStop()
        ScanProblem.BluetoothOff -> SetupStop.BluetoothOff
        ScanProblem.LocationOff -> SetupStop.LocationOff
        ScanProblem.NoAdapterFound -> SetupStop.NoAdapterFound
        ScanProblem.CouldNotConnect -> SetupStop.CouldNotConnect
        ScanProblem.NotAnAdapter -> SetupStop.NotAnAdapter
        ScanProblem.AdapterSilent -> SetupStop.AdapterSilent
        ScanProblem.NoCar -> SetupStop.CarSilent
        ScanProblem.NewStandard -> SetupStop.NewStandard
        ScanProblem.LinkLost -> SetupStop.LinkLost
        ScanProblem.Paused -> SetupStop.Paused
    }

    private fun permissionStop(): SetupStop = when (bluetooth.missing()) {
        BluetoothAsk.InSettings -> settingsStop()
        BluetoothAsk.Prompt, BluetoothAsk.Showing, BluetoothAsk.Nothing -> SetupStop.PermissionMissing
    }

    private fun settingsStop(): SetupStop = when (phone) {
        PhoneKind.Android -> SetupStop.PermissionInAndroidSettings
        PhoneKind.Iphone -> SetupStop.PermissionInIphoneSettings
    }

    private fun stopFor(cut: SearchCut): SetupStop = when (cut) {
        SearchCut.NewSearch -> SetupStop.SearchReplaced
        SearchCut.Read -> SetupStop.PickedInTheApp
        SearchCut.Dismissed -> SetupStop.SearchDismissed
    }

    private fun stageFor(stage: GuidedStage): SetupStage = when (stage) {
        GuidedStage.Searching -> SetupStage.Searching
        GuidedStage.Reading -> SetupStage.Reading
    }
}
