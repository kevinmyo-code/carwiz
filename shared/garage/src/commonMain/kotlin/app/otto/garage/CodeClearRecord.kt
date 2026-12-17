package app.otto.garage

import app.otto.model.Miles
import app.otto.obd.DtcCode
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class CodeClearRecord(
    val at: Long,
    val before: List<String>,
    val end: String,
    val cameBack: List<String> = emptyList(),
    val miles: Int? = null,
) {
    fun clear(): CodeClear? {
        val end = when (end) {
            CLEARED -> ClearEnd.Cleared
            CAME_BACK -> ClearEnd.CameBack(codes(cameBack) ?: return null)
            UNCONFIRMED -> ClearEnd.Unconfirmed
            else -> return null
        }
        return CodeClear(Instant.fromEpochMilliseconds(at), codes(before) ?: return null, end, miles?.let(::Miles))
    }

    companion object {
        private const val CLEARED = "Cleared"
        private const val CAME_BACK = "CameBack"
        private const val UNCONFIRMED = "Unconfirmed"

        fun of(clear: CodeClear) = CodeClearRecord(
            at = clear.at.toEpochMilliseconds(),
            before = clear.before.map { it.value },
            end = when (clear.end) {
                ClearEnd.Cleared -> CLEARED
                is ClearEnd.CameBack -> CAME_BACK
                ClearEnd.Unconfirmed -> UNCONFIRMED
            },
            cameBack = (clear.end as? ClearEnd.CameBack)?.codes.orEmpty().map { it.value },
            miles = clear.miles?.value,
        )

        fun clears(records: List<CodeClearRecord>): List<CodeClear>? = records.map { it.clear() ?: return null }

        private fun codes(texts: List<String>): List<DtcCode>? = texts.map { DtcCode.parse(it) ?: return null }
    }
}
