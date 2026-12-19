package app.otto.voice

import kotlinx.datetime.TimeZone

class LiveFacts(
    private val tools: CarTools,
    private val issues: KnownIssues,
    private val memory: Memory,
    private val names: CallName,
    private val zone: () -> TimeZone,
) {
    private var told: String? = null

    suspend fun setup(): LiveSetup {
        val state = state()
        val facts = facts(state).also { told = it }
        return LiveSetup(OttoBrief.compose(state).text, facts, OttoTool.entries, state.units)
    }

    suspend fun opening(): Opening = OpeningQuestion.opening(tools.car(), names.read().takeIf { memory.recall() != Recall.Off })

    suspend fun changed(): String? {
        val now = facts(state())
        if (now == told) return null
        told = now
        return now
    }

    private fun state(): BriefState = BriefState(tools.car(), tools.adapter(), tools.units(), BriefVoice.SpeechToSpeech)

    private suspend fun facts(state: BriefState): String {
        val facts = OttoBrief.facts(state.car, state.adapter, issues.glance(state.car), memory.recall(), state.units, zone())
        return names.facts()?.let { "$facts\n$it" } ?: facts
    }
}
