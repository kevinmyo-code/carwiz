package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.cartools.CodeFactsShown
import app.otto.cartools.FrameLookup
import app.otto.cartools.FrameSheet
import app.otto.cartools.frameFor
import app.otto.garage.DriveTrend
import app.otto.garage.SavedCar
import app.otto.garage.activeCodes
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun TroubleCodeRoute(
    car: SavedCar,
    code: DtcCode,
    units: Units,
    checks: OwnCarCheckPages,
    trendOf: suspend (LivePid) -> DriveTrend?,
    onDeeperLook: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screen = rememberCoroutineScope()
    val page = remember(checks, car.id, code) { checks.codeFacts(car.id, code, screen) }
    val facts by page.shown.collectAsStateWithLifecycle()
    val lookup = remember(car, code, units) { car.frameFor(code, units) }
    val reading = (lookup as? FrameLookup.Saved)?.sheet?.trendReading
    val trend by produceState<DriveTrend?>(null, car, code, reading) { value = reading?.let { trendOf(it) } }
    TroubleCodeScreen(code, car.details.make, car.activeKinds(code), facts, lookup, trend, onDeeperLook, onBack, modifier)
}

@Composable
fun TroubleCodeScreen(
    code: DtcCode,
    make: String?,
    kinds: Set<CodeKind>,
    facts: CodeFactsShown,
    lookup: FrameLookup,
    trend: DriveTrend?,
    onDeeperLook: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CheckPageBody(stringResource(R.string.card_code_label), line = null, onBack, modifier, foot = onDeeperLook?.let { { DeeperLookFoot(it) } }) {
        item { CodeHero(code, make, kinds, (lookup as? FrameLookup.Saved)?.sheet) }
        if (facts is CodeFactsShown.Shown) codeFacts(facts.lookup)
        item { FreezeFrameBlock(lookup) }
        trend?.let { item { FrameTrendBlock(it) } }
    }
}

@Composable
private fun DeeperLookFoot(onDeeperLook: () -> Unit) {
    Foot { CallPill(stringResource(R.string.code_deeper_look), stringResource(R.string.code_deeper_look_about), onDeeperLook) }
}

@Composable
private fun CodeHero(code: DtcCode, make: String?, kinds: Set<CodeKind>, sheet: FrameSheet?) {
    val colors = OttoTheme.colors
    val loud = kinds.any { chipTone(it) == ChipTone.Alert }
    val ink = if (loud) colors.onAlert else colors.ink
    Column(
        Modifier.fillMaxWidth().background(if (loud) colors.alert else colors.card, OttoTheme.shapes.card).padding(OttoSpace.block),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.tight),
    ) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Text(code.value, style = OttoTheme.type.code.copy(fontSize = 40.sp, lineHeight = 44.sp), color = ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.tight), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
                kinds.sortedBy { it.ordinal }.forEach { kind ->
                    val tone = chipTone(kind)
                    Chip(stringResource(kindTag(kind)), if (tone == ChipTone.Alert) ChipTone.OnAlert else tone)
                }
            }
        }
        Text(codeMeaning(code, make), style = OttoTheme.type.strong, color = ink)
        sheet?.let { Text(stringResource(it.condition.words.read, dayAndTimeText(it.readAt)), style = OttoTheme.type.body, color = ink) }
    }
}

private fun SavedCar.activeKinds(code: DtcCode): Set<CodeKind> =
    scans.lastOrNull()?.reads?.activeCodes()?.firstOrNull { it.code == code }?.kinds.orEmpty()
