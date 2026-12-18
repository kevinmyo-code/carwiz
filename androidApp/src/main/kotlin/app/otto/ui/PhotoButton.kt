package app.otto.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R

@Composable
fun PhotoButton(onCamera: (() -> Unit)?, onGallery: () -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        CallKey(stringResource(R.string.call_photo), OttoIcons.Camera, onClick = { open = true })
        Menu(expanded = open, onDismiss = { open = false }) {
            if (onCamera != null) {
                MenuRow(stringResource(R.string.call_photo_camera), onClick = {
                    open = false
                    onCamera()
                })
            }
            MenuRow(stringResource(R.string.call_photo_gallery), onClick = {
                open = false
                onGallery()
            })
        }
    }
}
