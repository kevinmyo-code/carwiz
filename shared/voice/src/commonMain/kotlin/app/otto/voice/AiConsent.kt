package app.otto.voice

object AiConsent {
    const val NEVER = 0
    const val VERSION = 3

    fun agreed(version: Int): Boolean = version >= VERSION
}
