package app.otto.voice

import app.otto.model.EngineDrawing
import app.otto.model.LeakSpot

data class LeakMap(val title: String, val drawing: EngineDrawing, val spots: List<LeakSpot>, val sources: List<String>) {
    val caption: String
        get() = if (drawing.ofThisCar) "Simplified top view. Hoses can run differently on your car." else "A typical engine from above, not a map of yours."

    val sites: List<String> get() = sources.map { it.substringAfter("://").substringBefore('/').removePrefix("www.") }.distinct()
}
