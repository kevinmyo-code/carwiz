package app.otto.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.theme.OttoTheme
import app.otto.voice.Photo

@Composable
fun PhotoBubble(photo: Photo, modifier: Modifier = Modifier) {
    val sent = stringResource(R.string.call_photo_sent)
    val image = remember(photo) { thumbnail(photo) }
    Box(
        modifier
            .widthIn(max = 220.dp)
            .clip(OttoTheme.shapes.card)
            .background(OttoTheme.colors.ink)
            .semantics { contentDescription = sent },
    ) {
        if (image != null) {
            Image(image, contentDescription = null)
        } else {
            Text(sent, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), style = OttoTheme.type.body, color = OttoTheme.colors.onInk)
        }
    }
}

private fun thumbnail(photo: Photo): ImageBitmap? {
    val options = BitmapFactory.Options().apply { inSampleSize = THUMBNAIL_SAMPLE }
    return BitmapFactory.decodeByteArray(photo.bytes, 0, photo.bytes.size, options)?.asImageBitmap()
}

private const val THUMBNAIL_SAMPLE = 4
