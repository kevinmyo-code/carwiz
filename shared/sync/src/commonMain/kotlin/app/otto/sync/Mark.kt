package app.otto.sync

import kotlin.jvm.JvmInline

@JvmInline
internal value class Mark(val wire: String) {
    val isHeld: Boolean get() = wire.startsWith(HELD)

    val agreed: String? get() = wire.removePrefix(HELD).ifEmpty { null }

    fun held(): Mark = if (isHeld) this else Mark(HELD + wire)

    companion object {
        private const val HELD = "?"

        val Offered = Mark("")

        fun agreed(digest: String) = Mark(digest)
    }
}
