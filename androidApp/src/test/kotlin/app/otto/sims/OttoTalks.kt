package app.otto.sims

import app.otto.voice.Consultant
import app.otto.voice.LanguageModel
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

class Brain(val model: LanguageModel, val consultant: Consultant)

class OttoTalks(
    private val out: File,
    private val meter: SpendMeter,
    private val limits: TalkLimits,
    private val key: String?,
    private val brain: (SimScenario, TalkBudget) -> Brain,
) {
    private val spendFile = Mutex()

    suspend fun all(scenarios: List<SimScenario>, parallel: Int): List<SimRecord> {
        require(out.list().isNullOrEmpty()) { "$out holds an earlier run. Move it away, or name another folder with -Potto.talk.out" }
        scenarios.forEach { mailbox(it).mkdirs() }
        val permits = Semaphore(parallel)
        return coroutineScope { scenarios.map { async { permits.withPermit { talk(it) } } }.awaitAll() }
    }

    private suspend fun talk(scenario: SimScenario): SimRecord {
        val budget = TalkBudget(meter)
        val brain = brain(scenario, budget)
        val owner = MailboxOwner(mailbox(scenario), scenario.turns.firstOrNull(), limits)
        var record = SimRecord(null, emptyList(), emptyList())
        try {
            record = SimWorld(scenario).call(brain.model, owner, brain.consultant) { soFar ->
                record = soFar
                save(scenario, soFar)
                println(withoutKey(turnLine(scenario, soFar)))
                budget.refusal?.let { throw it }
            }
        } catch (trouble: Exception) {
            currentCoroutineContext().ensureActive()
            record = record.copy(trouble = "the talk stopped in turn ${record.turns.size + 1}: ${budget.refusal ?: trouble}")
        }
        save(scenario, record)
        val end = record.trouble ?: "the talk is over after ${record.turns.size} turns"
        WholeFile.write(File(mailbox(scenario), OVER), withoutKey(end))
        println(withoutKey("${scenario.name} $end"))
        return record
    }

    private suspend fun save(scenario: SimScenario, record: SimRecord) {
        WholeFile.write(File(out, "${scenario.name}.json"), withoutKey(record.json().toString()))
        spendFile.withLock { WholeFile.write(File(out, SPEND), meter.json().toString()) }
    }

    private fun turnLine(scenario: SimScenario, record: SimRecord): String {
        val turn = record.turns.last()
        return "${scenario.name} turn ${record.turns.size}, ${meter.spent} of ${meter.cap} spent, tools[${turn.calls.joinToString(",") { it.name }}]  ${turn.reply.take(REPLY_SHOWN)}"
    }

    private fun withoutKey(text: String): String = key?.let { text.replace(it, "[key]") } ?: text

    private fun mailbox(scenario: SimScenario) = File(out, scenario.name)

    private companion object {
        const val SPEND = "spend.json"
        const val OVER = "over.txt"
        const val REPLY_SHOWN = 100
    }
}
