package app.otto.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import app.otto.theme.OttoSize
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import app.otto.voice.Photo

@Composable
fun PhotoBubble(photo: Photo, thumbnails: Thumbnails, modifier: Modifier = Modifier) {
    val image by produceState(thumbnails.cached(photo), photo) { value = thumbnails.of(photo) }
    Box(
        modifier
            .size(OttoSize.photoWidth, OttoSize.photoHeight)
            .clip(OttoTheme.shapes.field)
            .border(OttoStroke.rule, OttoTheme.colors.line, OttoTheme.shapes.field),
    ) {
        image?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(OttoSize.photoWidth, OttoSize.photoHeight)) }
    }
}
