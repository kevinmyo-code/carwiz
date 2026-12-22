package app.otto.voice

import kotlinx.coroutines.delay

class FakeCodePlaybooks(
    private val takesMs: Long = 0,
    private val answer: (String) -> PlaybookLookup = { PlaybookLookup.NoPlaybook(CarCode(it, "Meaning not known")) },
) : CodePlaybooks {
    val asked = mutableListOf<String>()

    override suspend fun lookUp(code: String): PlaybookLookup {
        asked += code
        delay(takesMs)
        return answer(code)
    }
}
