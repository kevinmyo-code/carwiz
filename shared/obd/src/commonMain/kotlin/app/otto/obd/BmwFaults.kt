package app.otto.obd

import kotlin.jvm.JvmInline

@JvmInline
value class BmwCode private constructor(val value: String) {
    companion object {
        private val format = Regex("[0-9A-F]{4}|[0-9A-F]{6}")

        fun parse(text: String): BmwCode? = if (format.matches(text)) BmwCode(text) else null

        internal fun of(bytes: List<Int>): BmwCode = BmwCode(bytes.joinToString("") { it.hexByte() })
    }
}

enum class BmwFaultService { Kwp2000, Uds }

data class BmwFault(val code: BmwCode, val status: Int)

sealed interface BmwFaults {
    data class Read(val service: BmwFaultService, val faults: List<BmwFault>) : BmwFaults

    data object AdapterCannotAddress : BmwFaults

    data object DmeSilent : BmwFaults

    data object DmeRefused : BmwFaults
}
