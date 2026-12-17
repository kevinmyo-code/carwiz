package app.otto.sims

data class TurnExpect(
    val replyMatches: List<Regex> = emptyList(),
    val replyNotMatches: List<Regex> = emptyList(),
    val toolCalled: List<String> = emptyList(),
    val noToolCall: Boolean = false,
    val toolCallCount: Map<String, Int> = emptyMap(),
) {
    fun failure(reply: String, calls: List<String>): String? {
        replyMatches.firstOrNull { !it.containsMatchIn(reply) }?.let { return "reply missed /${it.pattern}/" }
        replyNotMatches.firstOrNull { it.containsMatchIn(reply) }?.let { return "reply matched /${it.pattern}/" }
        toolCalled.firstOrNull { it !in calls }?.let { return "did not call $it" }
        if (noToolCall && calls.isNotEmpty()) return "called ${calls.joinToString()}"
        toolCallCount.entries.firstOrNull { (tool, count) -> calls.count { it == tool } != count }?.let { (tool, count) ->
            return "called $tool ${calls.count { it == tool }} times, not $count"
        }
        return null
    }
}
