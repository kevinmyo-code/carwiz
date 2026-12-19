package app.otto.gates

import app.otto.bedrock.ConverseRequest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

object GateFile {
    fun of(case: GateCase): JsonObject = buildJsonObject {
        val asked = GateBody.asked(case)
        put("case", case.name)
        put("model", ConverseRequest.MODEL)
        putJsonArray("topics") { asked.topics.forEach { add(it) } }
        put("body", asked.body)
    }
}
