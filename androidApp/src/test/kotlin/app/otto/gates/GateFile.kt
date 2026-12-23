package app.otto.gates

import app.otto.anthropic.MessagesRequest
import app.otto.bedrock.ConverseRequest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object GateFile {
    fun of(case: GateCase): JsonObject = buildJsonObject {
        val asked = GateBody.asked(case)
        put("case", case.name)
        putJsonArray("topics") { asked.brief.topics.forEach { add(it) } }
        put("model", MessagesRequest.MODEL)
        put("body", MessagesRequest.body(asked))
        putJsonObject("stand_in") {
            put("model", ConverseRequest.MODEL)
            put("body", ConverseRequest.body(asked))
        }
    }
}
