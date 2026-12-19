package app.otto.obd

import app.otto.model.TroubleCodeFormat
import kotlin.jvm.JvmInline

@JvmInline
value class DtcCode private constructor(val value: String) {
    companion object {
        fun parse(text: String): DtcCode? = if (TroubleCodeFormat.matches(text)) DtcCode(text) else null

        internal fun of(high: Int, low: Int): DtcCode =
            DtcCode("${"PCBU"[high shr 6]}${(high shr 4) and 0x3}${(high and 0xF).toString(16).uppercase()}${low.hexByte()}")
    }
}
