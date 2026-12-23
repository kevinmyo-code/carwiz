package app.otto.voice

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FixedLines(
    val takes: Map<ClipKind, Int>,
    @SerialName("gates_ms") val gatesMs: Map<ClipKind, List<Int>>,
    val tones: Map<ClipKind, Tone>,
    val lines: List<FixedLine>,
) {
    fun clips(): List<LineTake> = lines.flatMap { line -> (0 until takes.getValue(line.kind)).map { LineTake(line.kind, line.words, it) } }

    fun words(kind: ClipKind): List<String> = lines.filter { it.kind == kind }.map { it.words }
}

@Serializable
data class FixedLine(val kind: ClipKind, val words: String, @SerialName("leads_into") val leadsInto: String? = null)

data class LineTake(val kind: ClipKind, val words: String, val take: Int)
