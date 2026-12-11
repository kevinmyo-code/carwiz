package app.otto.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoTheme

@Composable
fun PhotoButton(onCamera: (() -> Unit)?, onGallery: () -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        SecondButton(stringResource(R.string.call_photo), { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (onCamera != null) Choice(stringResource(R.string.call_photo_camera)) {
                open = false
                onCamera()
            }
            Choice(stringResource(R.string.call_photo_gallery)) {
                open = false
                onGallery()
            }
        }
    }
}

@Composable
private fun Choice(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink) }, onClick = onClick)
}
