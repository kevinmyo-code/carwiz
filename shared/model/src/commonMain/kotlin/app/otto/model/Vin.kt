package app.otto.model

import kotlin.jvm.JvmInline

@JvmInline
value class Vin private constructor(val value: String) {
    override fun toString(): String = "VIN ending ${value.takeLast(4)}"

    companion object {
        private val format = Regex("[A-HJ-NPR-Z0-9]{17}")

        fun parse(text: String): Vin? = if (format.matches(text)) Vin(text) else null
    }
}
