package app.otto.walk

import android.graphics.Rect
import android.hardware.camera2.CameraCharacteristics
import android.util.Size
import android.util.SizeF
import app.otto.garage.walk.WalkFrame

class Lens(private val focalMm: Float, private val sensorMm: SizeF, private val sensorPixels: Size, private val active: Rect) {
    fun focalPx(width: Int, height: Int): Double {
        val shrunk = maxOf(maxOf(width, height).toDouble() / active.width(), minOf(width, height).toDouble() / active.height())
        return focalMm / sensorMm.width * sensorPixels.width * shrunk
    }

    companion object {
        fun of(camera: CameraCharacteristics): Lens? {
            val focal = camera[CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]?.singleOrNull() ?: return null
            val sensor = camera[CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE] ?: return null
            val pixels = camera[CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE] ?: return null
            val active = camera[CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE] ?: return null
            return Lens(focal, sensor, pixels, active)
        }
    }
}

fun Lens?.frame(width: Int, height: Int) = WalkFrame(width, height, this?.focalPx(width, height))
