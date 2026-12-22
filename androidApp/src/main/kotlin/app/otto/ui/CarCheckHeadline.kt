package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.model.Units
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.check.CheckHeadline
import app.otto.voice.check.HeadlineFix
import app.otto.voice.check.NothingSoFar
import app.otto.voice.check.SinceClear
import app.otto.voice.check.soFar
import kotlin.math.roundToInt

private const val NO_BREAK_SPACE = '\u00A0'

private class HeadlineWords(val word: String, val line: String)

@Composable
fun CheckHeadlineBlock(headline: CheckHeadline, guest: GuestCar, units: Units, fix: HeadlineFix?, actions: CarCheckActions) {
    val words = headlineWords(headline, guest, units)
    StatusBlock(
        tone = if (headline.isAlarm) StatusTone.Alert else StatusTone.Plain,
        word = words.word,
        line = words.line,
        foot = fix?.let { headlineButton(it, actions) },
    )
}

private fun headlineButton(fix: HeadlineFix, actions: CarCheckActions): @Composable () -> Unit = when (fix) {
    HeadlineFix.LookUpAgain -> { -> MainButton(stringResource(R.string.try_again), actions.onLookUpAgain, Modifier.fillMaxWidth()) }
    HeadlineFix.FixVin -> { -> MainButton(stringResource(R.string.check_fix_vin), actions.onFixVin, Modifier.fillMaxWidth()) }
}

@Composable
private fun headlineWords(headline: CheckHeadline, guest: GuestCar, units: Units): HeadlineWords {
    val buying = guest.reason == GuestReason.Buying
    return when (headline) {
        is CheckHeadline.VinsDiffer -> HeadlineWords(stringResource(R.string.check_vins_differ), stringResource(R.string.check_vins_differ_line))
        is CheckHeadline.PermanentCodes -> HeadlineWords(stringResource(R.string.check_permanent), stringResource(R.string.check_permanent_line, headline.codes.joinToString { it.code }))
        is CheckHeadline.ClearedRecently -> HeadlineWords(clearedWord(headline.since, units), stringResource(R.string.check_cleared_line))
        is CheckHeadline.ActiveCodes -> activeWords(headline, buying)
        CheckHeadline.CodesNotRead -> HeadlineWords(stringResource(R.string.home_codes_not_read), stringResource(R.string.check_codes_not_read_line))
        CheckHeadline.VinUnknown ->
            HeadlineWords(stringResource(R.string.check_vin_unknown), stringResource(if (guest.given != null) R.string.check_vin_unknown_typed else R.string.check_vin_unknown_read))
        is CheckHeadline.LookupFailed -> HeadlineWords(stringResource(R.string.check_lookup_failed), stringResource(R.string.check_lookup_failed_line))
        is CheckHeadline.RecallsToCheck -> HeadlineWords(
            pluralStringResource(R.plurals.check_recalls, headline.recalls, headline.recalls),
            pluralStringResource(R.plurals.check_recalls_line, headline.recalls, headline.recalls, headline.vehicle.several),
        )
        CheckHeadline.StillLooking -> HeadlineWords(stringResource(R.string.check_looking), stringResource(R.string.check_looking_line, guest.spoken.orEmpty()))
        is CheckHeadline.NothingFound -> HeadlineWords(stringResource(R.string.check_nothing), stringResource(nothingFoundLine(headline.soFar(guest.reason))))
    }
}

@Composable
private fun activeWords(headline: CheckHeadline.ActiveCodes, buying: Boolean): HeadlineWords {
    val count = headline.codes.size
    return if (headline.isAlarm) {
        HeadlineWords(pluralStringResource(R.plurals.check_active, count, count), stringResource(if (buying) R.string.check_active_buying else R.string.check_active_helping))
    } else {
        HeadlineWords(pluralStringResource(R.plurals.check_pending, count, count), stringResource(R.string.check_pending_line))
    }
}

@Composable
private fun clearedWord(since: SinceClear, units: Units): String = when (since) {
    is SinceClear.Driven -> units.distance.fromKilometres(since.kilometres).roundToInt().let { distance ->
        if (distance == 0) stringResource(R.string.check_just_cleared) else stringResource(R.string.check_cleared_distance, drivenText(since, units).replace(' ', NO_BREAK_SPACE))
    }
    is SinceClear.WarmedUp -> if (since.times == 0) stringResource(R.string.check_just_cleared) else pluralStringResource(R.plurals.check_cleared_drives, since.times, since.times)
    SinceClear.NotRead -> error("codes with no read clear distance were called recently cleared")
}

@StringRes
private fun nothingFoundLine(soFar: NothingSoFar): Int = when (soFar) {
    NothingSoFar.ReadBuying -> R.string.check_nothing_read_buying
    NothingSoFar.ReadHelping -> R.string.check_nothing_read_helping
    NothingSoFar.PartlyRead -> R.string.check_nothing_partly_read
    NothingSoFar.VinOnly -> R.string.check_nothing_vin
    NothingSoFar.PartlyVin -> R.string.check_nothing_partly_vin
}
