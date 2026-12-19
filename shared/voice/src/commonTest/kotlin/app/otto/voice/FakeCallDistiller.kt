package app.otto.voice

class FakeCallDistiller(vararg answers: Distilled) : CallDistiller {
    private val answers = ArrayDeque(answers.toList())
    val asked = mutableListOf<Pair<PastCall, List<Remembered>>>()
    val profiles = mutableListOf<List<ProfileAnswer>>()

    override suspend fun distill(call: PastCall, known: List<Remembered>, profile: List<ProfileAnswer>): Distilled {
        asked += call to known
        profiles += profile
        return answers.removeFirstOrNull() ?: error("the distiller was asked more often than the test scripts")
    }
}
