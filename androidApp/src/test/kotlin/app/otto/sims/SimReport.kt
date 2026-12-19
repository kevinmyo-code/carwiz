package app.otto.sims

class SimReport(private val model: String, private val runs: Int, private val records: Map<SimScenario, List<SimRecord>>) {
    fun short(): List<String> = records.filter { (scenario, done) -> done.count(SimRecord::passed) < scenario.passesNeeded(runs) }.keys.map { it.name }

    fun markdown(): String = buildString {
        appendLine("Model: `$model`")
        appendLine()
        appendLine("| Scenario | Passed | Needed | Most common failure |")
        appendLine("| --- | --- | --- | --- |")
        records.entries.sortedBy { it.key.name }.forEach { (scenario, done) ->
            val failure = done.flatMap(SimRecord::failures).groupingBy { it }.eachCount().maxByOrNull { it.value }?.let { (why, count) -> "$why ($count)" }
            appendLine("| ${scenario.name} | ${done.count(SimRecord::passed)}/${done.size} | ${scenario.passesNeeded(runs)} | ${failure.orEmpty().replace("|", "/")} |")
        }
    }
}
