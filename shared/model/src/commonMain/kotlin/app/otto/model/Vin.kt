package app.otto.model

import kotlin.jvm.JvmInline

@JvmInline
value class Vin private constructor(val value: String) {
    companion object {
        private val format = Regex("[A-HJ-NPR-Z0-9]{17}")

        fun parse(text: String): Vin? = if (format.matches(text)) Vin(text) else null
    }
}
