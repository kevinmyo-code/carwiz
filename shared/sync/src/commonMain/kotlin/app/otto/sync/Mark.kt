package app.otto.sync

import kotlin.jvm.JvmInline

@JvmInline
internal value class Mark(val wire: String) {
    val isHeld: Boolean get() = wire.startsWith(HELD)

    val agreed: String? get() = wire.removePrefix(HELD).ifEmpty { null }

    companion object {
        private const val HELD = "?"

        fun agreed(digest: String) = Mark(digest)

        fun held(before: Mark?) = Mark(HELD + before?.agreed.orEmpty())
    }
}
