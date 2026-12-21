package app.otto.voice

import app.otto.model.EnginePlan
import app.otto.model.LeakSpot

data class LeakMap(val engine: String?, val plan: EnginePlan, val spots: List<LeakSpot>, val sources: List<String>) {
    val title: String get() = engine ?: "Any engine"

    val caption: String
        get() = if (engine == null) "A typical engine from above, not a map of yours." else "Simplified top view. Hoses can run differently on your car."

    val sites: List<String> get() = sources.map { it.substringAfter("://").substringBefore('/').removePrefix("www.") }.distinct()

    companion object {
        fun ofAnyEngine(spots: List<LeakSpot>, sources: List<String>): LeakMap = LeakMap(engine = null, EngineShape.TYPICAL, spots, sources)
    }
}
