package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.model.BuildFacts
import app.otto.model.Vin
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.VinLookup
import app.otto.voice.check.CheckHeadline
import app.otto.voice.check.LookupTrouble

@Composable
fun VinSaysBlock(guest: GuestCar, trouble: LookupTrouble?, onLookUpAgain: (() -> Unit)?) {
    val vin = guest.vin ?: return
    val decoded = vin.lookup as? VinLookup.Decoded
    ListBlock(head = stringResource(R.string.check_vin_says)) {
        FactRow(stringResource(R.string.detail_vin), vin.vin.value, style = OttoTheme.type.code)
        trouble?.let { LookupTroubleLine(it, onLookUpAgain) }
        if (decoded == null) return@ListBlock
        val build = decoded.details.build
        decoded.details.engine?.let { FactRow(stringResource(R.string.detail_engine), builtEngine(it, BuildFacts(null, it, build).engineKind)) }
        build.trim?.let { FactRow(stringResource(R.string.check_trim), it) }
        build.transmission?.let { FactRow(stringResource(R.string.build_gearbox), gearboxText(it)) }
        build.drive?.let { FactRow(stringResource(R.string.build_drive), stringResource(driveName(it))) }
        build.plant?.let { FactRow(stringResource(R.string.build_plant), it.place) }
        decoded.warnings.sorted().forEach { BlockLine(stringResource(warningText(it))) }
        if (guest.reason == GuestReason.Buying) BlockLine(stringResource(R.string.check_ad_same))
    }
}

@Composable
private fun LookupTroubleLine(trouble: LookupTrouble, onLookUpAgain: (() -> Unit)?) = when (trouble) {
    LookupTrouble.NoSuchVin -> BlockLine(stringResource(R.string.check_vin_unknown))
    LookupTrouble.NoAnswer -> {
        BlockLine(stringResource(R.string.check_lookup_failed))
        onLookUpAgain?.let { QuietButton(stringResource(R.string.try_again), it, Modifier.wordsAtStart()) }
    }
}

@Composable
fun VinsBlock(differ: CheckHeadline.VinsDiffer, reason: GuestReason, onFix: (() -> Unit)?) {
    Block(spacing = OttoSpace.row) {
        WholeVin(stringResource(R.string.check_you_typed), differ.typed)
        WholeVin(stringResource(R.string.check_car_says), differ.fromCar)
        Text(
            stringResource(if (reason == GuestReason.Buying) R.string.check_compare_buying else R.string.check_compare_helping),
            style = OttoTheme.type.body,
            color = OttoTheme.colors.ink,
        )
        onFix?.let { MainButton(stringResource(R.string.check_fix_vin), it, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun WholeVin(whose: String, vin: Vin) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
        Text(whose, style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        Text(
            vin.value,
            Modifier.fillMaxWidth().background(OttoTheme.colors.sunk, OttoTheme.shapes.field).padding(OttoSpace.gutter),
            style = OttoTheme.type.code,
            color = OttoTheme.colors.ink,
        )
    }
}
