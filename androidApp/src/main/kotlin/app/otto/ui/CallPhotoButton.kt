package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.otto.voice.Photo

@Composable
fun CallPhotoButton(
    onChosen: (suspend () -> Photo) -> Unit,
    onTrouble: (PhotoTrouble) -> Unit,
    modifier: Modifier = Modifier,
) {
    val picks = rememberPhotoPicks(onChosen, onNoPhotoApp = { onTrouble(PhotoTrouble.NoPhotoApp) }, onCameraRefused = { onTrouble(PhotoTrouble.CameraRefused) })
    PhotoButton(onCamera = picks.onCamera, onGallery = picks.onGallery, modifier = modifier)
}
