package app.otto.voice

import app.otto.model.Units
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object ToolSchema {
    fun parameters(tool: OttoTool, units: Units): JsonObject? {
        val parameters = tool.parameters(units)
        if (parameters.isEmpty()) return null
        return buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                parameters.forEach { parameter ->
                    putJsonObject(parameter.name) {
                        schema(parameter.type)
                        put("description", parameter.description)
                    }
                }
            }
            val required = parameters.filter { it.required }
            if (required.isNotEmpty()) putJsonArray("required") { required.forEach { add(it.name) } }
        }
    }

    private fun JsonObjectBuilder.schema(type: ParameterType) {
        when (type) {
            ParameterType.Integer -> put("type", "integer")
            ParameterType.Number -> put("type", "number")
            ParameterType.Text -> put("type", "string")
            ParameterType.YesNo -> put("type", "boolean")
            is ParameterType.OneOf -> {
                put("type", "string")
                putJsonArray("enum") { type.values.forEach { add(it) } }
            }
        }
    }
}
