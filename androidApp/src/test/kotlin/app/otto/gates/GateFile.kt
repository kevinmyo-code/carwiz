package app.otto.gates

import app.otto.gemini.GeminiRoute
import app.otto.gemini.GeminiTextRequest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object GateFile {
    fun of(case: GateCase): JsonObject = buildJsonObject {
        put("case", case.name)
        put("url", GeminiRoute.Direct(key = "").streamUrl(GeminiTextRequest.MODEL))
        put("body", GateBody.of(case))
    }
}
