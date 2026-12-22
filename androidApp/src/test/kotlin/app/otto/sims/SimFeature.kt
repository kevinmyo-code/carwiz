package app.otto.sims

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@JvmInline
value class SimFeature(val tag: String)

object SimFeatures {
    const val FILE_PROPERTY = "otto.sims.features"

    val known: Map<SimFeature, String> by lazy {
        val file = File(requireNotNull(System.getProperty(FILE_PROPERTY)) { "the test task sets $FILE_PROPERTY to tools/sims/features.json" })
        Json.parseToJsonElement(file.readText()).jsonObject.getValue("features").jsonObject.entries.associate { (tag, about) -> SimFeature(tag) to about.jsonPrimitive.content }
    }

    fun named(tag: String): SimFeature =
        SimFeature(tag).takeIf { it in known } ?: throw IllegalArgumentException("$tag is not a feature in tools/sims/features.json: ${known.keys.joinToString { it.tag }}")
}
