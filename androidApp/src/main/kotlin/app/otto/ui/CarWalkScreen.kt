package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.model3d.CarBuildProgress
import app.otto.garage.model3d.FEWEST_WALK_PHOTOS
import app.otto.garage.walk.CarWalk
import app.otto.garage.walk.WalkPhase
import app.otto.garage.walk.WalkRing
import app.otto.garage.walk.WalkTrouble
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val introLines = listOf(R.string.walk_intro_light, R.string.walk_intro_room, R.string.walk_intro_frame, R.string.walk_intro_laps)

private enum class WalkAsk { Build, StartOver }

@Composable
fun CarWalkScreen(
    carName: String,
    phase: WalkPhase,
    walk: CarWalk,
    badPhotos: CarBuildProgress?,
    bearing: () -> Double?,
    picture: @Composable (Modifier) -> Unit,
    actions: CarWalkActions,
    modifier: Modifier = Modifier,
) {
    if (phase is WalkPhase.CameraOn) {
        CarWalkLive(phase, walk, bearing, picture, actions, modifier)
        return
    }
    Column(modifier) {
        TopBar(actions.onBack)
        ScreenTitle(stringResource(R.string.walk_title), line = carName)
        when (phase) {
            WalkPhase.Loading -> Unit
            WalkPhase.Unreadable -> Unreadable(actions.onStartOver)
            is WalkPhase.Resting -> if (walk.photos == 0) Intro(phase.trouble, actions) else Report(walk, badPhotos, phase.trouble, actions)
            is WalkPhase.CameraOn -> Unit
        }
    }
}

@Composable
private fun Unreadable(onStartOver: () -> Unit) {
    Note(stringResource(R.string.walk_not_read))
    SecondButton(stringResource(R.string.walk_start_over), onStartOver, Modifier.padding(horizontal = OttoSpace.section))
}

@Composable
private fun Trouble(trouble: WalkTrouble?, onAppSettings: () -> Unit) {
    trouble ?: return
    Banner(
        stringResource(trouble.text),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        actions = if (trouble == WalkTrouble.CameraRefused) ({ SecondButton(stringResource(R.string.app_settings), onAppSettings) }) else null,
    )
}

@Composable
private fun Intro(trouble: WalkTrouble?, actions: CarWalkActions) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = OttoSpace.row),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            Trouble(trouble, actions.onAppSettings)
            Block(spacing = OttoSpace.row) {
                Text(stringResource(R.string.walk_intro_what), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
                introLines.forEach { Text(stringResource(it), style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
                Text(stringResource(R.string.walk_intro_start), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
            }
        }
        BigFoot { MainButton(stringResource(R.string.walk_start), actions.onStart, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun Report(walk: CarWalk, badPhotos: CarBuildProgress?, trouble: WalkTrouble?, actions: CarWalkActions) {
    var ask by rememberSaveable { mutableStateOf<WalkAsk?>(null) }
    val gaps = WalkRing.entries.filterNot(walk::isRound)
    val startOver = stringResource(R.string.walk_start_over)
    val onStartOver = { ask = WalkAsk.StartOver }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = OttoSpace.row),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            Trouble(trouble, actions.onAppSettings)
            badPhotos?.let { CarBuildStatus(it) }
            StatusBlock(
                StatusTone.Plain,
                stringResource(if (gaps.isEmpty()) R.string.walk_all_done else R.string.walk_missing),
                line = pluralStringResource(R.plurals.walk_photos, walk.photos, walk.photos),
            )
            if (gaps.isNotEmpty()) {
                ListBlock {
                    Ruled(gaps) { ring ->
                        BlockRow {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(lapName(ring)), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
                                Muted(missingText(walk, ring))
                            }
                        }
                    }
                }
            }
            if (badPhotos == null || gaps.isNotEmpty()) QuietButton(startOver, onStartOver)
        }
        BigFoot {
            val build = stringResource(R.string.walk_build)
            val onBuild = { ask = WalkAsk.Build }
            when {
                gaps.isNotEmpty() -> {
                    if (badPhotos == null) SecondButton(build, onBuild, Modifier.fillMaxWidth(), enabled = walk.photos >= FEWEST_WALK_PHOTOS)
                    MainButton(stringResource(R.string.walk_fill_gaps), actions.onStart, Modifier.fillMaxWidth())
                }
                badPhotos != null -> MainButton(startOver, onStartOver, Modifier.fillMaxWidth())
                else -> MainButton(build, onBuild, Modifier.fillMaxWidth())
            }
        }
    }
    val close = { ask = null }
    when (ask) {
        null -> Unit
        WalkAsk.Build -> BuildSheet(onBuild = { close(); actions.onBuild() }, onDismiss = close)
        WalkAsk.StartOver -> DeleteSheet(
            title = stringResource(R.string.walk_start_over_title),
            body = stringResource(R.string.walk_start_over_body),
            onDelete = { close(); actions.onStartOver() },
            onDismiss = close,
        )
    }
}

@Composable
private fun BuildSheet(onBuild: () -> Unit, onDismiss: () -> Unit) {
    Sheet(
        title = stringResource(R.string.walk_build_title),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(stringResource(R.string.walk_build_confirm), onBuild, Modifier.weight(1f))
        },
    ) {
        Text(stringResource(R.string.walk_build_body), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
    }
}

@Composable
private fun BigFoot(buttons: @Composable () -> Unit) {
    CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
        Foot { Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) { buttons() } }
    }
}

@PreviewLightDark
@Composable
private fun CarWalkPreview() {
    OttoTheme {
        CarWalkScreen(
            carName = "Daily driver",
            phase = WalkPhase.Resting(trouble = null),
            walk = CarWalk(),
            badPhotos = null,
            bearing = { null },
            picture = {},
            actions = CarWalkActions({}, {}, {}, {}, {}, {}, {}, {}),
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
