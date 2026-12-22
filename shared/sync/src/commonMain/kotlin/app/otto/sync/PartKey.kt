package app.otto.sync

import kotlin.jvm.JvmInline
import kotlinx.serialization.json.JsonElement

@JvmInline
value class PartKey(val names: List<String>)

fun partKey(vararg names: String): PartKey = PartKey(names.asList())

typealias Parts = Map<PartKey, JsonElement>
