package app.otto.ui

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.car3d.Car3dStage
import app.otto.car3d.StagePhase
import app.otto.garage.model3d.CarPaint
import app.otto.model.Units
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
fun CarStage(car: String, photo: CarPhoto?, actions: CarPhotoActions, in3d: CarIn3d?, units: Units, modifier: Modifier = Modifier) {
    val picks = rememberPhotoPicks(
        onChosen = {
            in3d?.onPhotoInstead?.invoke(true)
            actions.onChosen(it)
        },
        actions.onNoPhotoApp,
        actions.onCameraRefused,
    )
    val shown = in3d?.takeUnless { photo != null && it.photoInstead }
    var tries by remember(shown?.ready) { mutableIntStateOf(0) }
    val stage = remember(shown?.ready, tries) { shown?.ready?.let(::Car3dStage) }
    var painting by rememberSaveable { mutableStateOf(false) }
    val extras = PhotoExtras(
        onRemove = actions.onRemove.takeIf { photo != null },
        photoInstead = in3d?.photoInstead?.takeIf { photo != null },
        onPhotoInstead = { in3d?.onPhotoInstead?.invoke(it) },
        onPaint = { painting = true }.takeIf { shown != null },
    )
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (photo == null && in3d == null) NoPicture(picks) else Picture(car, photo, shown, stage, picks, extras)
        when {
            stage?.phase is StagePhase.Failed -> QuietButton(stringResource(R.string.car_3d_reload), { tries++ })
            shown != null && shown.paint == null -> QuietButton(stringResource(R.string.car_3d_paint_pick), { painting = true })
        }
    }
    stage?.tapped?.let { spot -> CarPartSheet(spot, checkNotNull(in3d).historyOf(spot), units, onDismiss = stage::leave) }
    if (painting && shown != null) CarPaintSheet(shown.paint, shown.onPaint, onDismiss = { painting = false })
}

private class PhotoExtras(val onRemove: (() -> Unit)?, val photoInstead: Boolean?, val onPhotoInstead: (Boolean) -> Unit, val onPaint: (() -> Unit)?)

@Composable
private fun Picture(car: String, photo: CarPhoto?, shown: CarIn3d?, stage: Car3dStage?, picks: PhotoPicks, extras: PhotoExtras) {
    val turning = stage?.takeUnless { it.phase is StagePhase.Failed }
    Box(Modifier.fillMaxWidth().height(OttoSize.carStage).clip(OttoTheme.shapes.card).background(OttoTheme.colors.sunk)) {
        when {
            shown != null && turning != null -> CarTurntable(car, turning, shown.paint ?: CarPaint.UntilPicked, shown.due, Modifier.fillMaxSize())
            photo == null -> CarOutline(Modifier.align(Alignment.Center))
            else -> CarPhotoFill(photo, stringResource(R.string.car_photo_of, car), Modifier.fillMaxSize())
        }
        PhotoMenu(picks, extras, Modifier.align(Alignment.BottomEnd).padding(OttoSpace.row)) { open ->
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
        PhotoMenu(picks, extras = null) { open -> MainButton(stringResource(R.string.car_photo_add), open) }
    }
}

@Composable
private fun CarOutline(modifier: Modifier = Modifier) = Icon(OttoIcons.Car, contentDescription = null, modifier = modifier.size(OttoSize.carOutline), tint = OttoTheme.colors.muted)

@Composable
private fun PhotoMenu(picks: PhotoPicks, extras: PhotoExtras?, modifier: Modifier = Modifier, anchor: @Composable (open: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val pick = { action: () -> Unit ->
        open = false
        action()
    }
    Box(modifier) {
        anchor { open = true }
        Menu(expanded = open, onDismiss = { open = false }) {
            extras?.photoInstead?.let { MenuRow(stringResource(if (it) R.string.car_3d_show else R.string.car_3d_show_photo), onClick = { pick { extras.onPhotoInstead(!it) } }) }
            extras?.onPaint?.let { MenuRow(stringResource(R.string.car_3d_paint_change), onClick = { pick(it) }) }
            picks.onCamera?.let { MenuRow(stringResource(R.string.call_photo_camera), onClick = { pick(it) }) }
            MenuRow(stringResource(R.string.call_photo_gallery), onClick = { pick(picks.onGallery) })
            extras?.onRemove?.let { MenuRow(stringResource(R.string.remove_photo), onClick = { pick(it) }) }
        }
    }
}
