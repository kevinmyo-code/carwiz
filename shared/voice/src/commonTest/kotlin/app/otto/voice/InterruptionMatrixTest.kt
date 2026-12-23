package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

internal class InterruptionMatrixTest {
    private data class Row(val pace: ReplyPace, val stage: ReplyStage, val interruption: Interruption) {
        val name: String get() = "$interruption at $stage, $pace pace"
    }

    private val rows: List<Row> =
        (ReplyStage.entries.flatMap { stage -> Interruption.entries.map { Row(ReplyPace.Standard, stage, it) } } +
            listOf(ReplyPace.SlowModel, ReplyPace.LongAudio).flatMap { pace ->
                ReplyStage.entries.flatMap { stage -> (listOf(Interruption.Words, Interruption.Cough) + Interruption.NODS).map { Row(pace, stage, it) } }
            }).filterNot { it.interruption in Interruption.NODS && it.stage == ReplyStage.AfterReplyFinished }

    @Test
    fun eachPacePlaysItsAudioWhereItsStagesAreTimed() {
        for (pace in ReplyPace.entries) {
            runTest {
                val call = InterruptedCall(this, pace, InterruptionPlan(expected = Outcome.ResumesRest))
                call.run()
                assertEquals(ReplyPace.ASKED_AT_MS, call.answerer.turnsAtMs.first(), "$pace")
                assertEquals(pace.audio, call.speechOut.played.map { it.startMs..it.endMs }, "$pace")
            }
        }
    }

    @Test
    fun ottoFallsSilentForEveryInterruptionThenResumesOrAnswersAndTalksOnThroughAShortNod() {
        val failures = rows.mapNotNull { row ->
            val at = row.pace.startOf(row.stage) ?: return@mapNotNull null
            val plan = row.interruption.at(at)
            var failure: String? = null
            runTest {
                val call = InterruptedCall(this, row.pace, plan)
                call.run()
                val played = call.speechOut.played
                val found = violations(plan, row.pace, played, call.answerer.asked, call.speechOut.apologisedAtMs) + atFullVolumeOverTheUser(plan, call.speechOut)
                val timeline = played.joinToString { "${it.words.trim()} ${it.startMs}-${it.endMs}" }
                if (found.isNotEmpty()) failure = "${row.name}, at $at ms: ${found.joinToString("; ")}\n  played $timeline"
            }
            failure
        }
        assertTrue(failures.isEmpty(), "${failures.size} rows failed:\n${failures.joinToString("\n")}")
    }

    @Test
    fun aQuestionInTheReplyStandsAfterANoiseAndIsVoidOnceWordsCutItShort() {
        val failures = rows.mapNotNull { row ->
            val at = row.pace.startOf(row.stage) ?: return@mapNotNull null
            val plan = row.interruption.at(at)
            val cutShort = plan.expected is Outcome.AnswersNewQuestion && row.stage != ReplyStage.AfterReplyFinished
            var void = false
            runTest {
                val call = InterruptedCall(this, row.pace, plan)
                call.run()
                void = call.answerer.interruptions > 0
            }
            "${row.name}: void is $void".takeIf { void != cutShort }
        }
        assertTrue(failures.isEmpty(), "${failures.size} rows failed:\n${failures.joinToString("\n")}")
    }

    private fun violations(plan: InterruptionPlan, pace: ReplyPace, played: List<FakeSpeechOut.Played>, asked: List<String>, apologies: List<Long>): List<String> {
        val overTheUser = played.filter { sentence -> plan.silentDuring.any { sentence.startMs < it.last && sentence.endMs > it.first } }
            .map { "\"${it.words.trim()}\" played over the user from ${it.startMs} to ${it.endMs}" }
        val apologised = listOfNotNull(apologies.takeIf { it.isNotEmpty() }?.let { "apologised at $it" })
        return overTheUser + apologised + missed(plan.expected, played, played.filter { it.endMs - it.startMs == pace.audioMs }.map { it.words }, asked)
    }

    private fun atFullVolumeOverTheUser(plan: InterruptionPlan, speechOut: FakeSpeechOut): List<String> {
        val overTheUser = plan.speech.flatMap { listOf(it.first, minOf(it.last, it.first + OnsetTurns.TALKED_OVER_MS) - 1) }
            .filter { atMs -> speechOut.played.any { atMs in it.startMs until it.endMs } && speechOut.lowers.lastOrNull { it.atMs <= atMs }?.on != true }
            .map { "at full volume over the user at $it" }
        return overTheUser + listOfNotNull("still lowered at the end of the call".takeIf { speechOut.lowered })
    }

    private fun missed(expected: Outcome, played: List<FakeSpeechOut.Played>, whole: List<String>, asked: List<String>): List<String> = when (expected) {
        is Outcome.AnswersNewQuestion -> {
            val answer = Interruption.FOLLOW_UP_ANSWER.map { it.words }
            val answered = whole.filter { it in answer }
            played.filter { it.words in ReplyPace.ANSWER && it.endMs > expected.cutAtMs }
                .map { "\"${it.words.trim()}\" of the cut reply played until ${it.endMs}, after the cut at ${expected.cutAtMs}" } +
                listOfNotNull(
                    "the follow-up answer played whole as $answered".takeIf { answered != answer },
                    "asked $asked".takeIf { asked != listOf(ReplyPace.QUESTION, expected.question) },
                )
        }
        Outcome.ResumesRest -> listOfNotNull(
            "the reply played whole as $whole".takeIf { whole != ReplyPace.ANSWER },
            "asked $asked".takeIf { asked != listOf(ReplyPace.QUESTION) },
        )
        Outcome.NeverStops -> listOfNotNull(
            "the reply played as ${played.map { it.words }}".takeIf { whole != ReplyPace.ANSWER || played.size != whole.size },
            "asked $asked".takeIf { asked != listOf(ReplyPace.QUESTION) },
        )
    }
}
