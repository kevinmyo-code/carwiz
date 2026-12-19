package app.otto.ui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.robolectric.shadows.ShadowDialog

fun Activity.screen(name: String): Bitmap {
    val view = window.decorView
    val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    view.draw(Canvas(image))
    return saved(name, image)
}

fun Activity.screenWithSheet(name: String): Bitmap {
    val view = window.decorView
    val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(image)
    view.draw(canvas)
    checkNotNull(ShadowDialog.getLatestDialog()?.window) { "no sheet is open" }.decorView.draw(canvas)
    return saved(name, image)
}

private fun saved(name: String, image: Bitmap): Bitmap {
    val folder = File("build/screens").apply { mkdirs() }
    File(folder, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return image
}

fun Bitmap.assertCorner(expected: Color) {
    assertEquals(Integer.toHexString(expected.toArgb()), Integer.toHexString(getPixel(width - 2, height - 2)))
}

fun Bitmap.shows(expected: Color): Boolean {
    val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    return expected.toArgb() in pixels
}

fun Bitmap.assertShows(expected: Color) {
    assertTrue(shows(expected), "no pixel is ${Integer.toHexString(expected.toArgb())}")
}

fun Bitmap.assertTopCorner(expected: Color) {
    assertEquals(Integer.toHexString(expected.toArgb()), Integer.toHexString(getPixel(width - 2, 1)))
}

fun Bitmap.assertShowsNot(unexpected: Color) {
    val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    assertTrue(unexpected.toArgb() !in pixels, "a pixel is ${Integer.toHexString(unexpected.toArgb())}")
}
