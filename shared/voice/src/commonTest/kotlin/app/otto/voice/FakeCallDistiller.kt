package app.otto.voice

class FakeCallDistiller(vararg answers: Distilled) : CallDistiller {
    private val answers = ArrayDeque(answers.toList())
    val asked = mutableListOf<Pair<PastCall, List<Remembered>>>()
    val profiles = mutableListOf<List<ProfileAnswer>>()
    val listed = mutableListOf<List<RepairCase>>()

    override suspend fun distill(call: PastCall, known: List<Remembered>, profile: List<ProfileAnswer>, cases: List<RepairCase>): Distilled {
        asked += call to known
        profiles += profile
        listed += cases
        return answers.removeFirstOrNull() ?: error("the distiller was asked more often than the test scripts")
    }
}
