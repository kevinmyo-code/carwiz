package app.otto.garage.walk

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2

class LookDirection(val heading: Double, val pitch: Double)

fun lookAlong(east: Double, north: Double, up: Double) =
    LookDirection(degrees(atan2(east, north)).mod(360.0), degrees(asin(up.coerceIn(-1.0, 1.0))))

private fun degrees(radians: Double) = radians * 180 / PI
