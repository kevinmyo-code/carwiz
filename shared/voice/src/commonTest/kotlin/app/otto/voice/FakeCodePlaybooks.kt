package app.otto.voice

class FakeCodePlaybooks(private val answer: (String) -> PlaybookLookup = { PlaybookLookup.NoPlaybook(it) }) : CodePlaybooks {
    val asked = mutableListOf<String>()

    override suspend fun lookUp(code: String): PlaybookLookup {
        asked += code
        return answer(code)
    }
}
