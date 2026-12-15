package app.otto.gemini

import app.otto.voice.Distilled
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryId
import app.otto.voice.MemoryKind
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

object GeminiDistilAnswer {
    private const val LEARN = "learn"
    private const val REPLACE = "replace"
    private const val MENTIONED = "mentioned"
    private const val RESOLVE = "resolve"

    val ACTIONS = listOf(LEARN, REPLACE, MENTIONED, RESOLVE)
    val KINDS = MemoryKind.entries.map { it.wire }

    fun of(text: String): Distilled.Changes? {
        val answer = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (unreadable: SerializationException) {
            null
        } ?: return null
        val note = answer.text("note").orEmpty()
        val changes = (answer["changes"] as? JsonArray ?: return null).map { (it as? JsonObject)?.let(::change) ?: return null }
        return Distilled.Changes(note, changes)
    }

    private fun change(change: JsonObject): MemoryChange? {
        val id = change.text("id")?.let(::MemoryId)
        val text = change.text("text")
        return when (change.text("action")) {
            LEARN -> MemoryKind.entries.firstOrNull { it.wire == change.text("kind") }?.let { kind -> text?.let { MemoryChange.Learn(kind, it) } }
            REPLACE -> id?.let { memory -> text?.let { MemoryChange.Replace(memory, it) } }
            MENTIONED -> id?.let(MemoryChange::Mentioned)
            RESOLVE -> id?.let(MemoryChange::Resolve)
            else -> null
        }
    }
}
