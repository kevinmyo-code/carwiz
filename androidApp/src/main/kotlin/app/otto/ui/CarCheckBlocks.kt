package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.GuestReason
import app.otto.voice.check.CarCheck
import app.otto.voice.check.CheckHeadline
import app.otto.voice.check.CheckStep
import app.otto.voice.check.VinEntry
import app.otto.voice.check.VinTrouble
import app.otto.voice.check.canEdit
import app.otto.voice.check.canFixMismatch
import app.otto.voice.check.headlineFix
import app.otto.voice.check.isBusy
import app.otto.voice.check.troubleUnderHeadline

private val reasons = listOf(GuestReason.Buying, GuestReason.Friend)

@Composable
fun CarCheckBlocks(check: CarCheck, scan: ScanState, units: Units, callLive: Boolean, actions: CarCheckActions) {
    when (check) {
        is CarCheck.Asking -> StartBlock(check, scan, callLive, actions)
        is CarCheck.Known -> KnownCarBlocks(check, scan, units, callLive, actions)
    }
}

@Composable
private fun StartBlock(check: CarCheck.Asking, scan: ScanState, callLive: Boolean, actions: CarCheckActions) {
    Block(spacing = OttoSpace.row) {
        Text(stringResource(R.string.check_title), Modifier.semantics { heading() }, style = OttoTheme.type.state, color = OttoTheme.colors.ink)
        when {
            callLive -> Muted(stringResource(R.string.check_on_call))
            check.step.isBusy -> CheckProgress(check.step, scan, actions.read)
            else -> {
                Text(stringResource(R.string.check_where), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
                ReasonChoice(check.reason, actions.onReason)
                VinAsk(check.entry, actions)
                SecondButton(stringResource(R.string.check_read), actions.read.onStart, Modifier.fillMaxWidth())
                ReadNotice(check.step, actions)
            }
        }
        Muted(stringResource(R.string.another_car_line))
    }
}

@Composable
private fun KnownCarBlocks(check: CarCheck.Known, scan: ScanState, units: Units, callLive: Boolean, actions: CarCheckActions) {
    val editing = check.canEdit(callLive)
    val headline = check.headline
    CheckHeadlineBlock(headline, check.guest, units, check.headlineFix(callLive), actions)
    if (check.step is CheckStep.LookingUp) Block { CheckProgress(check.step, scan, actions.read) }
    check.entry?.takeIf { editing }?.let { VinEntryBlock(it, canKeep = check.guest.vin != null, actions) }
    if (headline is CheckHeadline.VinsDiffer) VinsBlock(headline, check.reason, onFix = actions.onFixVin.takeIf { check.canFixMismatch(callLive) })
    if (check.guest.scan == null) {
        VinSaysBlock(check.guest, check.troubleUnderHeadline, onLookUpAgain = actions.onLookUpAgain.takeIf { editing })
        CarSaysBlock(check, scan, units, callLive, actions)
    } else {
        CarSaysBlock(check, scan, units, callLive, actions)
        VinSaysBlock(check.guest, check.troubleUnderHeadline, onLookUpAgain = actions.onLookUpAgain.takeIf { editing })
    }
    ReportsBlock(check.model, onAgain = actions.onReportsAgain)
    when (check.reason) {
        GuestReason.Buying -> BeforeYouPayBlock()
        GuestReason.Other -> if (editing) Block { ReasonChoice(picked = null, actions.onReason) }
        GuestReason.Friend -> Unit
    }
    if (!callLive) QuietButton(stringResource(R.string.check_another), actions.onStartOver)
    Muted(stringResource(R.string.another_car_line), Modifier.padding(horizontal = OttoSpace.row))
}

@Composable
private fun VinEntryBlock(entry: VinEntry, canKeep: Boolean, actions: CarCheckActions) {
    Block(spacing = OttoSpace.row) {
        VinAsk(entry, actions)
        if (canKeep) QuietButton(stringResource(R.string.cancel), actions.onKeepVin, Modifier.wordsAtStart())
    }
}

@Composable
private fun VinAsk(entry: VinEntry, actions: CarCheckActions) {
    VinField(entry.text, actions.onType, help = vinHelp(entry.trouble), isError = entry.trouble != null)
    when (val trouble = entry.trouble) {
        is VinTrouble.OwnCar -> MainButton(stringResource(R.string.open_car, trouble.name), { actions.onOpenCar(trouble.id) }, Modifier.fillMaxWidth())
        is VinTrouble.NotAVin, null -> MainButton(stringResource(R.string.check_look_up), actions.onLookUp, Modifier.fillMaxWidth(), enabled = entry.text.isNotBlank())
    }
}

@Composable
private fun vinHelp(trouble: VinTrouble?): String = when (trouble) {
    null -> stringResource(R.string.check_vin_help)
    is VinTrouble.NotAVin -> stringResource(R.string.vin_invalid)
    is VinTrouble.OwnCar -> stringResource(R.string.check_own_car, trouble.name)
}

@Composable
private fun ReasonChoice(picked: GuestReason?, onReason: (GuestReason) -> Unit) {
    SegmentedChoice(reasons, picked, word = { stringResource(reasonWord(it)) }, onPick = { it?.let(onReason) })
}

@StringRes
private fun reasonWord(reason: GuestReason): Int = when (reason) {
    GuestReason.Buying -> R.string.check_buying
    GuestReason.Friend, GuestReason.Other -> R.string.check_helping
}
