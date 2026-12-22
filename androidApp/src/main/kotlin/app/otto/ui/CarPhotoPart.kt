package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.storage.CarPhoto
import app.otto.theme.OttoSpace
import app.otto.voice.Photo

class CarPhotoActions(
    val onChosen: (suspend () -> Photo) -> Unit,
    val onRemove: () -> Unit,
    val onNoPhotoApp: () -> Unit,
    val onCameraRefused: () -> Unit,
)

@Composable
fun CarPhotoPart(photo: CarPhoto?, actions: CarPhotoActions) {
    val picks = rememberPhotoPicks(actions.onChosen, actions.onNoPhotoApp, actions.onCameraRefused)
    if (photo != null) {
        CarPhotoImage(photo)
        SecondButton(stringResource(R.string.remove_photo), actions.onRemove)
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.apart), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
            picks.onCamera?.let { SecondButton(stringResource(R.string.call_photo_camera), it) }
            SecondButton(stringResource(R.string.call_photo_gallery), picks.onGallery)
        }
    }
}
