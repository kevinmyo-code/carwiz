package app.otto.voice

object MemoryCaps {
    const val USER_FACTS = 30
    const val CAR_FACTS = 15
    const val OPEN_ISSUES = 5

    fun within(memories: List<Remembered>): List<Remembered> {
        val user = memories.filterIsInstance<Remembered.AboutUser>().newest(USER_FACTS)
        val carFacts = memories.filterIsInstance<Remembered.AboutCar>().groupBy { it.car }.values.flatMap { it.newest(CAR_FACTS) }
        val issues = memories.filterIsInstance<Remembered.OpenIssue>()
        val open = issues.filter { it.state == IssueState.Open }.groupBy { it.car }.values.flatMap { it.newest(OPEN_ISSUES) }
        val kept = (user + carFacts + open + issues.filter { it.state is IssueState.Resolved }).map { it.id }.toSet()
        return memories.filter { it.id in kept }
    }
}
