package app.otto.voice

enum class OttoVoice(val key: String) {
    Standard("standard"),
    Singaporean("singaporean"),
    ;

    companion object {
        private val startsIn = mapOf("SG" to Singaporean)

        fun ofKey(key: String): OttoVoice? = entries.firstOrNull { it.key == key }

        fun startingIn(regions: Set<String>): OttoVoice = regions.firstNotNullOfOrNull { startsIn[it.uppercase()] } ?: Standard
    }
}
