package app.otto.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import app.otto.storage.CarPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CarPhotoFill(photo: CarPhoto, description: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val longest = maxOf(constraints.maxWidth, constraints.maxHeight)
        val image by produceState<ImageBitmap?>(null, photo, longest) { value = decoded(photo, longest) }
        image?.let { Image(it, contentDescription = description, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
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
