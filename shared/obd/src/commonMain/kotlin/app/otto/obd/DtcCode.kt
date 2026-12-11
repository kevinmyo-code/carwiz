package app.otto.obd

import kotlin.jvm.JvmInline

@JvmInline
value class DtcCode private constructor(val value: String) {
    companion object {
        private val format = Regex("[PCBU][0-3][0-9A-F]{3}")

        fun parse(text: String): DtcCode? = if (format.matches(text)) DtcCode(text) else null

        internal fun of(high: Int, low: Int): DtcCode =
            DtcCode("${"PCBU"[high shr 6]}${(high shr 4) and 0x3}${(high and 0xF).toString(16).uppercase()}${low.hexByte()}")
    }
}
