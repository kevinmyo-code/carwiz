package app.otto.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.otto.storage.CarPhoto
import java.io.File
import kotlin.io.path.createTempDirectory

val photoSky = Color(0xFF7DB4E6)

fun carPhoto(): CarPhoto {
    val image = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(image)
    canvas.drawColor(photoSky.toArgb())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = Color(0xFF59605A).toArgb()
    canvas.drawRect(0f, 560f, 1200f, 800f, paint)
    paint.color = Color(0xFFB8322C).toArgb()
    canvas.drawRoundRect(RectF(220f, 380f, 980f, 600f), 60f, 60f, paint)
    canvas.drawRoundRect(RectF(380f, 270f, 800f, 420f), 70f, 70f, paint)
    paint.color = Color(0xFFCFE3F2).toArgb()
    canvas.drawRoundRect(RectF(420f, 300f, 760f, 400f), 40f, 40f, paint)
    paint.color = Color(0xFF1C1E1C).toArgb()
    canvas.drawCircle(380f, 610f, 80f, paint)
    canvas.drawCircle(820f, 610f, 80f, paint)
    val file = File(createTempDirectory("car-photos").toFile(), "car.jpg")
    file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return CarPhoto(file, savedAt = 1)
}
