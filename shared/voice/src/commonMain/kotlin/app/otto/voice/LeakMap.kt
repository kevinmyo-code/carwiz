package app.otto.voice

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot

data class LeakMap(val engine: String, val layout: EngineLayout, val turbo: Boolean, val spots: List<LeakSpot>, val sources: List<String>) {
    val sites: List<String> get() = sources.map { it.substringAfter("://").substringBefore('/').removePrefix("www.") }.distinct()
}
