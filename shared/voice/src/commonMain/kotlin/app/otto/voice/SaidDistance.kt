package app.otto.voice

import app.otto.model.DistanceUnit
import app.otto.model.Miles

data class SaidDistance(val value: Int, val unit: DistanceUnit) {
    val miles: Miles get() = unit.toMiles(value)

    val told: String get() = "$value ${unit.spoken}"

    val spoken: String get() = "${grouped(value)} ${unit.spoken}"

    private fun grouped(value: Int): String = value.toString().reversed().chunked(3).joinToString(",").reversed()
}
