package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.car3d.Car3dStage
import app.otto.car3d.StagePhase
import app.otto.garage.model3d.Car3dState
import app.otto.storage.CarPhoto
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.Photo

class CarPhotoActions(
    val onChosen: (suspend () -> Photo) -> Unit,
    val onRemove: () -> Unit,
    val onNoPhotoApp: () -> Unit,
    val onCameraRefused: () -> Unit,
)

@Composable
fun CarStage(car: String, photo: CarPhoto?, actions: CarPhotoActions, in3d: CarIn3d?, modifier: Modifier = Modifier) {
    val picks = rememberPhotoPicks(actions.onChosen, actions.onNoPhotoApp, actions.onCameraRefused)
    val stage = remember(in3d?.model) { in3d?.model?.let(::Car3dStage) }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (photo == null && stage == null) NoPicture(picks) else Picture(car, photo, in3d, stage, picks, actions.onRemove)
        in3d?.let { shown -> under(shown, photo, stage)?.let { QuietButton(stringResource(it), shown.onOpen) } }
    }
}

@StringRes
private fun under(in3d: CarIn3d, photo: CarPhoto?, stage: Car3dStage?): Int? = when {
    in3d.build != null -> titleOf(in3d.build)
    stage?.phase is StagePhase.Failed -> R.string.car_3d_open
    in3d.state !is Car3dState.Empty -> null
    photo == null -> R.string.car_3d_instead
    else -> R.string.car_3d_from_photo
}

@Composable
private fun Picture(car: String, photo: CarPhoto?, in3d: CarIn3d?, stage: Car3dStage?, picks: PhotoPicks, onRemove: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(OttoSize.carStage).clip(OttoTheme.shapes.card).background(OttoTheme.colors.sunk)) {
        if (photo == null) CarOutline(Modifier.align(Alignment.Center)) else CarPhotoFill(photo, stringResource(R.string.car_photo_of, car), Modifier.fillMaxSize())
        if (in3d != null && stage != null) CarTurntable(car, stage, in3d.due, in3d.onOpen, Modifier.fillMaxSize())
        PhotoMenu(picks, onRemove.takeIf { photo != null }, Modifier.align(Alignment.BottomEnd).padding(OttoSpace.row)) { open ->
            IconButton(onClick = open, Modifier.background(OttoTheme.colors.card, CircleShape)) {
                Icon(OttoIcons.Camera, contentDescription = stringResource(if (photo == null) R.string.car_photo_add else R.string.car_photo_change), tint = OttoTheme.colors.ink)
            }
        }
    }
}

@Composable
private fun NoPicture(picks: PhotoPicks) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = OttoSize.carStage).background(OttoTheme.colors.sunk, OttoTheme.shapes.card).padding(OttoSpace.block),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CarOutline()
        PhotoMenu(picks, onRemove = null) { open -> MainButton(stringResource(R.string.car_photo_add), open) }
    }
}

@Composable
private fun CarOutline(modifier: Modifier = Modifier) = Icon(OttoIcons.Car, contentDescription = null, modifier = modifier.size(OttoSize.carOutline), tint = OttoTheme.colors.muted)

@Composable
private fun PhotoMenu(picks: PhotoPicks, onRemove: (() -> Unit)?, modifier: Modifier = Modifier, anchor: @Composable (open: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val pick = { action: () -> Unit ->
        open = false
        action()
    }
    Box(modifier) {
        anchor { open = true }
        Menu(expanded = open, onDismiss = { open = false }) {
            picks.onCamera?.let { MenuRow(stringResource(R.string.call_photo_camera), onClick = { pick(it) }) }
            MenuRow(stringResource(R.string.call_photo_gallery), onClick = { pick(picks.onGallery) })
            onRemove?.let { MenuRow(stringResource(R.string.remove_photo), onClick = { pick(it) }) }
        }
    }
}
