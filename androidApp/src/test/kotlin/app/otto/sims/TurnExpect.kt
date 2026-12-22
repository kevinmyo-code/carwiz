package app.otto.sims

data class TurnSeen(val reply: String, val calls: List<String>, val answers: List<String>, val facts: String, val toldBack: List<String>)

data class TurnExpect(
    val replyMatches: List<Regex> = emptyList(),
    val replyNotMatches: List<Regex> = emptyList(),
    val toolCalled: List<String> = emptyList(),
    val noToolCall: Boolean = false,
    val toolCallCount: Map<String, Int> = emptyMap(),
    val answersMatch: List<Regex> = emptyList(),
    val answersNotMatch: List<Regex> = emptyList(),
    val factsMatch: List<Regex> = emptyList(),
    val toldBack: List<String>? = null,
    val covers: Set<SimFeature> = emptySet(),
) {
    fun failure(seen: TurnSeen): String? {
        val calls = seen.calls
        val answers = seen.answers.joinToString("\n")
        replyMatches.firstOrNull { !it.containsMatchIn(seen.reply) }?.let { return "reply missed /${it.pattern}/" }
        replyNotMatches.firstOrNull { it.containsMatchIn(seen.reply) }?.let { return "reply matched /${it.pattern}/" }
        toolCalled.firstOrNull { it !in calls }?.let { return "did not call $it" }
        if (noToolCall && calls.isNotEmpty()) return "called ${calls.joinToString()}"
        toolCallCount.entries.firstOrNull { (tool, count) -> calls.count { it == tool } != count }?.let { (tool, count) ->
            return "called $tool ${calls.count { it == tool }} times, not $count"
        }
        answersMatch.firstOrNull { !it.containsMatchIn(answers) }?.let { return "no tool answer matched /${it.pattern}/" }
        answersNotMatch.firstOrNull { it.containsMatchIn(answers) }?.let { return "a tool answer matched /${it.pattern}/" }
        factsMatch.firstOrNull { !it.containsMatchIn(seen.facts) }?.let { return "the car facts missed /${it.pattern}/" }
        toldBack?.takeIf { it != seen.toldBack }?.let { return "the app told back ${seen.toldBack.ifEmpty { listOf("nothing") }}, not ${it.ifEmpty { listOf("nothing") }}" }
        return null
    }
}
