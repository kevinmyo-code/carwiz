package app.otto.gates

import app.otto.model.CarId
import app.otto.voice.CallNote
import app.otto.voice.CarRecall
import app.otto.voice.IssueState
import app.otto.voice.MemoryId
import app.otto.voice.Recall
import app.otto.voice.Remembered
import kotlin.time.Duration.Companion.days
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

object GateRecalls {
    private const val OFF = "off"
    private const val UNREADABLE = "unreadable"
    private val knownKeys = setOf("user", "car", "issues", "calls", "unread")
    private val NOTED_ON = CALL_ON - 3.days

    fun parse(field: JsonElement?, car: CarId?): Recall = when (field) {
        JsonPrimitive(OFF) -> Recall.Off
        JsonPrimitive(UNREADABLE) -> Recall.Unreadable
        is JsonObject -> known(field, car)
        else -> throw IllegalArgumentException("\"recall\" must be \"$OFF\", \"$UNREADABLE\", or an object with ${knownKeys.joinToString()}")
    }

    private fun known(recall: JsonObject, car: CarId?): Recall.Known {
        val unknown = recall.keys - knownKeys
        require(unknown.isEmpty()) { "\"recall\" holds only ${knownKeys.joinToString()}, not ${unknown.sorted().joinToString()}" }
        val user = texts(recall, "user").mapIndexed { i, text -> Remembered.AboutUser(MemoryId("user-$i"), text, NOTED_ON, setOf(NOTED_ON)) }
        val carItems = listOf("car", "issues", "calls").any { texts(recall, it).isNotEmpty() }
        val cars = if (!carItems) emptyMap() else mapOf(requireNotNull(car) { "\"recall\" holds car memories, but the preset has no car" }.let { it to carRecall(recall, it) })
        val unread = recall["unread"]?.let { requireNotNull((it as? JsonPrimitive)?.intOrNull) { "\"recall\" \"unread\" must be a count of calls" } } ?: 0
        return Recall.Known(user, cars, List(unread) { NOTED_ON - it.days })
    }

    private fun carRecall(recall: JsonObject, car: CarId) = CarRecall(
        texts(recall, "car").mapIndexed { i, text -> Remembered.AboutCar(MemoryId("car-$i"), text, NOTED_ON, setOf(NOTED_ON), car) },
        texts(recall, "issues").mapIndexed { i, text -> Remembered.OpenIssue(MemoryId("issue-$i"), text, NOTED_ON, setOf(NOTED_ON), car, IssueState.Open) },
        texts(recall, "calls").map { CallNote(NOTED_ON, car, it) },
    )

    private fun texts(recall: JsonObject, key: String): List<String> {
        val field = recall[key] ?: return emptyList()
        val list = requireNotNull(field as? JsonArray) { "\"recall\" \"$key\" must be a list of text" }
        return list.map { requireNotNull((it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content) { "\"recall\" \"$key\" must be a list of text" } }
    }
}
