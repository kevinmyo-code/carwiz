package app.otto.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import app.otto.storage.CarPhoto
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CarPhotoImage(photo: CarPhoto, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = constraints.maxWidth
        val image by produceState<ImageBitmap?>(null, photo, width) { value = decoded(photo, width) }
        image?.let {
            Image(
                it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(it.width.toFloat() / it.height).clip(OttoTheme.shapes.field),
            )
        }
    }
}

@Composable
fun CarThumbnail(photo: CarPhoto, modifier: Modifier = Modifier) {
    val edge = with(LocalDensity.current) { OttoSize.thumbnail.roundToPx() }
    val image by produceState<ImageBitmap?>(null, photo, edge) { value = decoded(photo, edge) }
    Box(modifier.size(OttoSize.thumbnail).clip(OttoTheme.shapes.thumbnail).background(OttoTheme.colors.sunk)) {
        image?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(OttoSize.thumbnail)) }
    }
}

private suspend fun decoded(photo: CarPhoto, shortEdgePx: Int): ImageBitmap? = withContext(Dispatchers.IO) {
    val path = photo.file.path
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val shortEdge = minOf(bounds.outWidth, bounds.outHeight)
    if (shortEdge <= 0) return@withContext null
    var sample = 1
    while (shortEdge / (sample * 2) >= shortEdgePx) sample *= 2
    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
}
