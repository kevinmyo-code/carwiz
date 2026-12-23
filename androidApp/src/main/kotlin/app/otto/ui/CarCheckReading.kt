package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.cartools.ReadTrouble
import app.otto.cartools.trouble
import app.otto.garage.ScanState
import app.otto.voice.check.CheckStep

@Composable
fun CheckProgress(step: CheckStep, scan: ScanState, read: ScanActions) {
    if (step is CheckStep.LookingUp) {
        Muted(stringResource(R.string.check_looking_up))
        CallMeter(MeterMotion.Thinking, MeterSurface.Page)
        return
    }
    when (scan) {
        is ScanState.ReadingCar -> ScanReading(scan.adapter)
        is ScanState.Searching -> ScanSearching(emptyList(), read, pickWord = stringResource(R.string.scan))
        else -> {
            Muted(stringResource(R.string.scan_searching))
            CallMeter(MeterMotion.Thinking, MeterSurface.Page)
        }
    }
}

@Composable
fun ReadNotice(step: CheckStep, actions: CarCheckActions) {
    when (step) {
        is CheckStep.ReadStopped -> StopNotice(step.why.trouble, actions)
        is CheckStep.LastInOwnCar -> Banner(stringResource(R.string.check_last_in_own_car, step.name), line = stringResource(R.string.check_last_in_own_car_line)) {
            MainButton(stringResource(R.string.check_in_this_car), actions.read.onStart)
            QuietButton(stringResource(R.string.check_not_in_this_car), actions.read.onDismiss)
        }
        is CheckStep.ReadOwnCar -> Banner(stringResource(R.string.check_own_car_read, step.name), line = stringResource(R.string.check_own_car_read_line)) {
            MainButton(stringResource(R.string.open_car, step.name), { actions.onOpenCar(step.id) })
            QuietButton(stringResource(R.string.close), actions.read.onDismiss)
        }
        CheckStep.Waiting, CheckStep.Reading, is CheckStep.LookingUp -> Unit
    }
}

@Composable
private fun StopNotice(trouble: ReadTrouble, actions: CarCheckActions) {
    when (trouble) {
        is ReadTrouble.Problem -> ScanFailed(trouble.problem, actions.read)
        ReadTrouble.NoneNamedLikeAnAdapter -> Banner(stringResource(R.string.check_none_named), line = stringResource(R.string.check_none_named_line)) {
            MainButton(stringResource(R.string.check_pick_adapter), actions.onOpenAdapter)
            QuietButton(stringResource(R.string.close), actions.read.onDismiss)
        }
        ReadTrouble.DidNotFinish -> Banner(stringResource(R.string.check_not_finished), line = stringResource(R.string.check_not_finished_line)) {
            MainButton(stringResource(R.string.try_again), actions.read.onStart)
            QuietButton(stringResource(R.string.close), actions.read.onDismiss)
        }
    }
}
