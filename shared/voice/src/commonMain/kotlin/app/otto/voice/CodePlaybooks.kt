package app.otto.voice

interface CodePlaybooks {
    suspend fun lookUp(code: String): PlaybookLookup
}

sealed interface PlaybookLookup {
    data class NotACode(val said: String) : PlaybookLookup

    data class NoPlaybook(val code: String) : PlaybookLookup

    data class Found(val playbook: PlaybookFacts) : PlaybookLookup
}
