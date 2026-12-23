package app.otto.ui

import android.content.pm.ActivityInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.walk.CarWalk
import app.otto.garage.walk.SLOTS
import app.otto.garage.walk.WalkPhase
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val sidePanel = 320.dp

class CarWalkActions(
    val onStart: () -> Unit,
    val onInFront: () -> Unit,
    val onStartLap: () -> Unit,
    val onFinish: () -> Unit,
    val onBuild: () -> Unit,
    val onStartOver: () -> Unit,
    val onAppSettings: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun CarWalkLive(phase: WalkPhase.CameraOn, walk: CarWalk, bearing: () -> Double?, picture: @Composable (Modifier) -> Unit, actions: CarWalkActions, modifier: Modifier = Modifier) {
    KeepScreenOn()
    KeepRotation()
    TickOnEachPhoto(walk.photos)
    val showPicture = @Composable { place: Modifier ->
        Box(place.clip(OttoTheme.shapes.field).background(OttoTheme.colors.sunk).clipToBounds(), contentAlignment = Alignment.Center) { picture(Modifier.fillMaxSize()) }
    }
    BoxWithConstraints(modifier.padding(OttoSpace.row)) {
        if (maxWidth > maxHeight) {
            Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
                showPicture(Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.width(sidePanel).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
                    Say(phase)
                    Progress(phase, walk, bearing, actions)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
                Say(phase)
                showPicture(Modifier.weight(1f).fillMaxWidth())
                Progress(phase, walk, bearing, actions, if (pairsFit()) Modifier else Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()))
            }
        }
    }
}

@Composable
private fun Say(phase: WalkPhase.CameraOn) {
    val (loud, line) = when (phase) {
        is WalkPhase.InFront -> stringResource(R.string.walk_in_front) to stringResource(R.string.walk_in_front_line)
        is WalkPhase.Walking -> hintText(phase.hint) to null
        is WalkPhase.LapDone -> stringResource(R.string.walk_lap_done, phase.done.lap) to null
    }
    Block(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, spacing = OttoSpace.tight) {
        Text(loud, style = OttoTheme.type.state, color = OttoTheme.colors.ink)
        line?.let { Text(it, style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
    }
}

@Composable
private fun Progress(phase: WalkPhase.CameraOn, walk: CarWalk, bearing: () -> Double?, actions: CarWalkActions, modifier: Modifier = Modifier) {
    val filled = walk.slots(phase.ring)
    Block(modifier) {
        if (phase is WalkPhase.LapDone) {
            LapNumber(phase)
            LapHeight(phase)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.gutter), verticalAlignment = Alignment.CenterVertically) {
                WalkRingMap(filled, bearing, stringResource(R.string.walk_map, filled.size, SLOTS))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
                    LapNumber(phase)
                    if (pairsFit()) LapHeight(phase)
                    Muted(pluralStringResource(R.plurals.walk_photos, walk.photos, walk.photos))
                }
            }
            if (!pairsFit()) LapHeight(phase)
        }
        CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) { Buttons(phase, actions) }
    }
}

@Composable
private fun LapNumber(phase: WalkPhase.CameraOn) {
    Text(stringResource(R.string.walk_lap, phase.ring.lap), style = OttoTheme.type.subtitle, color = OttoTheme.colors.ink)
}

@Composable
private fun LapHeight(phase: WalkPhase.CameraOn) {
    Text(stringResource(holdText(phase.ring)), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
}

@Composable
private fun ColumnScope.Buttons(phase: WalkPhase.CameraOn, actions: CarWalkActions) {
    val wide = Modifier.fillMaxWidth()
    when (phase) {
        is WalkPhase.InFront -> MainButton(stringResource(R.string.walk_in_front_ready), actions.onInFront, wide)
        is WalkPhase.LapDone -> MainButton(stringResource(R.string.walk_start_lap, phase.ring.lap), actions.onStartLap, wide)
        is WalkPhase.Walking -> Unit
    }
    SecondButton(stringResource(R.string.walk_finish), actions.onFinish, wide)
}

@Composable
private fun TickOnEachPhoto(photos: Int) {
    val haptics = LocalHapticFeedback.current
    val felt = remember { mutableIntStateOf(photos) }
    LaunchedEffect(photos) {
        if (photos > felt.intValue) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        felt.intValue = photos
    }
}

@Composable
private fun KeepRotation() {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity) {
        val before = activity.requestedOrientation
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        onDispose { activity.requestedOrientation = before }
    }
}
