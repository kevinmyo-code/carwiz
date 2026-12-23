package app.otto.gates

import app.otto.voice.ModelMessage
import app.otto.voice.ModelPrompt
import app.otto.voice.ReplyLength
import app.otto.voice.SetupStop
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GateBodyTest {
    private fun contents(body: JsonObject) = body.getValue("messages").jsonArray.map { it.jsonObject }

    private fun parts(content: JsonObject) = content.getValue("content").jsonArray.map { it.jsonObject }

    private fun texts(content: JsonObject) = parts(content).mapNotNull { it["text"]?.jsonPrimitive?.content }.flatMap { it.split(PARAGRAPH) }

    private fun roles(contents: List<JsonObject>) = contents.map { it.getValue("role").jsonPrimitive.content }

    private val PARAGRAPH = "\n\n"

    private val copiedStops = mapOf(
        "PA" to SetupStop.PermissionMissing,
        "PC" to SetupStop.PermissionInAndroidSettings,
        "PB2" to SetupStop.PermissionMissing,
        "PC2" to SetupStop.PermissionInAndroidSettings,
        "PD" to SetupStop.PermissionMissing,
        "NF1" to SetupStop.NoAdapterFound,
        "NF2" to SetupStop.NoAdapterFound,
    )

    private fun case(history: String, car: String = "accord_2016_setup", turn: String? = null) =
        GateCases.parse("X1", """{"name": "X1", "car": "$car", "recall": "off", "history": $history, "user": "What does P0420 mean?"${turn?.let { ", \"turn\": $it" } ?: ""}}""")

    private val permissionMissing = "The adapter is not connected. ${SetupStop.PermissionMissing.nextStep}"

    private val askedToAllow = """[
        {"user": "OK, it's plugged in and the ignition's on."},
        {"tool": "connect_adapter", "args": {}, "response": ${JsonPrimitive(permissionMissing)}},
        {"otto": "Tap Allow on your screen."}
    ]"""

    private fun carried(carryOn: String, ask: String = "\"user\": \"Nothing popped up.\"") =
        GateCases.parse("X2", """{"name": "X2", "car": "accord_2016_never_adapter", "recall": "off", "history": $askedToAllow, $ask, "carry_on": $carryOn}""")

    private val connectedNoCodes = """{"stopped_on": "PermissionMissing", "then": {"connected": "OBDLink CX", "codes": []}}"""

    private fun called(content: JsonObject) = parts(content).single().getValue("toolUse").jsonObject

    private fun calledName(content: JsonObject) = called(content).getValue("name").jsonPrimitive.content

    private fun answered(content: JsonObject) = parts(content).single { "toolResult" in it }.getValue("toolResult").jsonObject

    private fun textsBeforeTheLengthNote(content: JsonObject, length: ReplyLength) = texts(content).also { assertEquals(length.note, it.last()) }.dropLast(1)

    private fun result(answered: JsonObject) = answered.getValue("content").jsonArray.single().jsonObject.getValue("json").jsonObject.getValue("result").jsonPrimitive.content

    private fun answerText(content: JsonObject) = result(answered(content))

    private fun calledNames(content: JsonObject) = parts(content).map { it.getValue("toolUse").jsonObject.getValue("name").jsonPrimitive.content }

    private fun answerTexts(content: JsonObject) = parts(content).mapNotNull { it["toolResult"]?.jsonObject?.let(::result) }

    @Test
    fun everySeedCaseBuildsABodyThatEndsOnItsUserWordsOrItsLastToolAnswer() {
        val cases = GateCases.all()
        assertTrue(cases.map { it.name }.containsAll(listOf("A1", "A4", "A9", "A10", "A11", "T1", "T2", "C3", "D2", "B1", "PA", "PC", "PB2", "PC2", "PD")), cases.map { it.name }.toString())
        cases.forEach { case ->
            val turns = contents(GateBody.of(case))
            val userAt = turns.indexOfLast { said -> texts(said).any { case.ask.text in it } }
            assertEquals("user", turns.last().getValue("role").jsonPrimitive.content, case.name)
            val toolRounds = case.turn.size + if (case.lookedUp.isEmpty()) 0 else 1
            assertEquals(turns.lastIndex - 2 * toolRounds, userAt, case.name)
            case.turn.lastOrNull()?.let { round ->
                assertEquals(round.calls.mapNotNull { it.response }, answerTexts(turns.last()).zip(round.calls).mapNotNull { (told, call) -> told.takeIf { call.response != null } }, case.name)
            }
        }
    }

    @Test
    fun everyCopiedSetupStopMatchesTheAppsText() {
        val cases = GateCases.all().associateBy { it.name }
        copiedStops.forEach { (name, stop) ->
            val case = cases.getValue(name)
            val answers = (case.history.flatMap { it.rounds } + case.turn).filterIsInstance<GateRound.Called>().flatMap { it.calls }.filter { it.tool == "connect_adapter" }
            assertTrue(answers.isNotEmpty(), name)
            answers.forEach { assertEquals("The adapter is not connected. ${stop.nextStep}", it.response, name) }
        }
    }

    @Test
    fun theSetUpAccordIsToldItsEngineOdometerAndAdapter() {
        val facts = texts(contents(GateBody.of(case("[]"))).first()).first()
        assertTrue("- Details: 2016 HONDA Accord, 2.4 L engine with 4 cylinders, gasoline." in facts, facts)
        assertTrue("- Odometer: 88400 miles told by the user on 2026-12-10, 3 days ago." in facts, facts)
        assertTrue("- OBD adapter: one has connected before, but none is connected now." in facts, facts)
        assertTrue("quick check" !in facts, facts)
    }

    @Test
    fun theAccordWithNoEngineSaysTheUserDidNotKnowIt() {
        val facts = texts(contents(GateBody.of(case("[]", car = "accord_2016_no_engine"))).first()).first()
        assertTrue("- Details: 2016 HONDA Accord, gasoline." in facts, facts)
        assertTrue("- Details the user did not know, so do not ask for them yet: engine." in facts, facts)
    }

    @Test
    fun theAccordWithNoAdapterSaysNoneHasEverConnected() {
        val facts = texts(contents(GateBody.of(case("[]", car = "accord_2016_never_adapter"))).first()).first()
        assertTrue("- OBD adapter: none has ever connected to this phone." in facts, facts)
    }

    @Test
    fun theScannedAccordDatesItsLastScanOnThePhonesDay() {
        val facts = texts(contents(GateBody.of(case("[]", car = "accord_2016_scanned_p0420"))).first()).first()
        assertTrue("- Last scan: 2026-12-11, 2 days ago." in facts, facts)
        assertTrue("- Trouble codes in the last scan: P0420 (Catalyst System Efficiency Below Threshold Bank 1). No adapter is connected" in facts, facts)
    }

    @Test
    fun aSilentCarSendsTheAppsCarSilentLiveBlockWithTheUsersWords() {
        val asked = texts(contents(GateBody.of(case("[]", car = "accord_2016_car_silent"))).last()).joinToString("\n")
        assertTrue("The car is not answering live data requests (the adapter answered, but the car's computer did not). The ignition may be off." in asked, asked)
        assertTrue("not read" !in asked.substringAfter("Live data the app added"), asked)
    }

    @Test
    fun theLeanTrimCarSendsItsLongTermTrimWithItsSign() {
        val asked = texts(contents(GateBody.of(GateCases.all().single { it.name == "L1" })).last()).joinToString("\n")
        assertTrue("- long term fuel trim bank 1: adding more fuel than normal, so the engine runs lean, averaging +10.2 %\n" in asked, asked)
        assertTrue("- short term fuel trim bank 1: normal, averaging +2.3 %\n" in asked, asked)
        assertTrue("- coolant temperature: normal\n" in asked, asked)
    }

    @Test
    fun aNormalTrimOnTheLeanSideIsSentAsLeanAndNotOnlyAsNormal() {
        val asked = texts(contents(GateBody.of(GateCases.all().single { it.name == "L2" })).last()).joinToString("\n")
        assertTrue("- long term fuel trim bank 1: normal, on the lean side, averaging +9.4 %\n" in asked, asked)
    }

    @Test
    fun aToolCallInTheHistoryIsReplayedWithItsAnswerUnderTheCallsId() {
        val history = """[
            {"user": "Is my engine OK?"},
            {"tool": "read_freeze_frame", "args": {}, "response": "No freeze frame is stored."},
            {"otto": "Nothing is stored, so it looks fine."}
        ]"""
        val turns = contents(GateBody.of(case(history))).drop(1)
        assertEquals(listOf("assistant", "user", "assistant", "user"), roles(turns))
        assertEquals("read_freeze_frame", calledName(turns[0]))
        assertEquals(called(turns[0]).getValue("toolUseId"), answered(turns[1]).getValue("toolUseId"))
        assertEquals("No freeze frame is stored.", answerText(turns[1]))
        assertEquals(listOf("Nothing is stored, so it looks fine."), texts(turns[2]))
        assertEquals("What does P0420 mean?", texts(turns[3]).first())
    }

    @Test
    fun ottosOpeningWordsBeforeTheFirstUserTurnAreReplayedAsTheAppSaysThem() {
        val history = """[
            {"otto": "Hi, I'm Otto."},
            {"otto": "What do you drive?"},
            {"user": "A Civic."},
            {"otto": "Got it."}
        ]"""
        val turns = contents(GateBody.of(case(history))).drop(1)
        assertEquals(listOf("assistant", "user", "assistant", "user"), roles(turns))
        val opening = texts(turns[0]).single()
        assertTrue(opening.startsWith("Hi, I'm Otto.") && opening.endsWith("What do you drive?"), opening)
        assertEquals("A Civic.", texts(turns[1]).first())
    }

    @Test
    fun aParallelStepIsReplayedAsOneModelContentOfCallsThenOneUserContentOfAnswersInCallOrder() {
        val history = """[
            {"user": "Is my catalytic converter bad?"},
            {"parallel": [
                {"tool": "read_freeze_frame", "args": {}, "response": "The frame."},
                {"tool": "read_monitor_tests", "args": {}, "response": "The tests."}
            ]},
            {"otto": "The catalyst test failed."}
        ]"""
        val turns = contents(GateBody.of(case(history))).drop(1)
        assertEquals(listOf("assistant", "user", "assistant", "user"), roles(turns))
        assertEquals(listOf("read_freeze_frame", "read_monitor_tests"), calledNames(turns[0]))
        assertEquals(listOf("The frame.", "The tests."), answerTexts(turns[1]))
    }

    @Test
    fun aParallelStepOfOneCallIsRefused() {
        val history = """[
            {"user": "Is my engine OK?"},
            {"parallel": [{"tool": "read_freeze_frame", "args": {}, "response": "None."}]},
            {"otto": "None."}
        ]"""
        assertFailsWith<IllegalArgumentException> { case(history) }
    }

    @Test
    fun aHistoryTurnThatEndsOnAToolCallIsRefused() {
        val history = """[{"user": "Is my engine OK?"}, {"tool": "read_freeze_frame", "args": {}, "response": "None."}]"""
        assertFailsWith<IllegalArgumentException> { case(history) }
    }

    @Test
    fun aToolTheDumperCannotReplayIsRefused() {
        val history = """[{"user": "Look deeper."}, {"tool": "consult", "args": {}, "response": "Done."}, {"otto": "Done."}]"""
        assertFailsWith<IllegalArgumentException> { case(history) }
    }

    @Test
    fun aTurnDumpsTheRequestAfterItsLastToolAnswer() {
        val turn = """[{"tool": "connect_adapter", "args": {}, "response": "The adapter is not connected."}]"""
        val turns = contents(GateBody.of(case("[]", turn = turn)))
        assertEquals(listOf("user", "assistant", "user"), roles(turns))
        assertTrue("What does P0420 mean?" in texts(turns[0]), texts(turns[0]).toString())
        assertEquals("connect_adapter", calledName(turns[1]))
        assertEquals(called(turns[1]).getValue("toolUseId"), answered(turns[2]).getValue("toolUseId"))
        assertEquals("The adapter is not connected.", answerText(turns[2]))
        assertEquals(listOf(ReplyLength.Told.note), texts(turns[2]))
    }

    @Test
    fun aTurnOfTwoCallsDumpsTheRequestAfterTheSecondAnswerWithToolsDeclaredButWithheld() {
        val turn = """[
            {"tool": "read_freeze_frame", "args": {}, "response": "No freeze frame is stored."},
            {"tool": "connect_adapter", "args": {}, "response": "The adapter is not connected."}
        ]"""
        val body = GateBody.of(case("[]", turn = turn))
        val turns = contents(body)
        assertEquals(listOf("read_freeze_frame", "connect_adapter"), listOf(turns[1], turns[3]).map { parts(it).single().getValue("toolUse").jsonObject.getValue("name").jsonPrimitive.content })
        assertEquals(listOf("toolResult", "text"), parts(turns.last()).map { it.keys.single() })
        assertEquals(listOf(ModelPrompt.ANSWER_WITHOUT_TOOLS, ReplyLength.Told.note), texts(turns.last()))
        assertTrue("toolConfig" in body, body.keys.toString())
    }

    @Test
    fun aTurnThatEndsOnOttosWordsIsRefused() {
        val turn = """[{"tool": "connect_adapter", "args": {}, "response": "Not connected."}, {"otto": "Tap Allow."}]"""
        assertFailsWith<IllegalArgumentException> { case("[]", turn = turn) }
    }

    @Test
    fun anEmptyTurnIsRefused() {
        assertFailsWith<IllegalArgumentException> { case("[]", turn = "[]") }
    }

    @Test
    fun aTurnStepWithAnUnknownKeyIsRefused() {
        val turn = """[{"tool": "connect_adapter", "args": {}, "response": "Not connected.", "said": "Tap Allow."}]"""
        assertFailsWith<IllegalArgumentException> { case("[]", turn = turn) }
    }

    @Test
    fun aTurnWithNoRoundLeftForWordsIsRefused() {
        val call = """{"tool": "connect_adapter", "args": {}, "response": "Not connected."}"""
        assertFailsWith<IllegalArgumentException> { case("[]", turn = "[$call, $call, $call]") }
    }

    @Test
    fun aCarryOnRunsTheOwedConnectAndAddsWhatItAnsweredAfterTheUsersWords() {
        val last = textsBeforeTheLengthNote(contents(GateBody.of(carried(connectedNoCodes))).last(), ReplyLength.Told)
        assertEquals("Nothing popped up.", last.first())
        assertTrue(last.last().startsWith("The app ran connect_adapter by itself"), last.last())
        assertTrue("Connected to OBDLink CX, and the first read worked. Tell the user it is connected, unless it already was. No trouble codes are stored." in last.last(), last.last())
    }

    @Test
    fun aCarryOnThatConnectsWithCodesReportsThem() {
        val carryOn = """{"stopped_on": "PermissionInAndroidSettings", "then": {"connected": "OBDLink CX", "codes": [{"code": "P0420", "meaning": "Catalyst System Efficiency Below Threshold Bank 1"}]}}"""
        val ran = textsBeforeTheLengthNote(contents(GateBody.of(carried(carryOn))).last(), ReplyLength.Told).last()
        assertTrue("Trouble codes: P0420 (Catalyst System Efficiency Below Threshold Bank 1)." in ran, ran)
    }

    @Test
    fun aCarryOnThatStopsAgainReportsTheStop() {
        val ran = textsBeforeTheLengthNote(contents(GateBody.of(carried("""{"stopped_on": "PermissionMissing", "then": "NoAdapterFound"}"""))).last(), ReplyLength.Told).last()
        assertTrue(ran.startsWith("The app ran connect_adapter by itself"), ran)
        assertTrue(SetupStop.NoAdapterFound.nextStep in ran, ran)
    }

    @Test
    fun aCarryOnThatConnectsTellsTheModelTheAdapterIsConnectedAndTheCarScanned() {
        val turns = contents(GateBody.of(carried(connectedNoCodes)))
        val facts = texts(turns.first()).first()
        assertTrue("- OBD adapter: OBDLink CX is connected now." in facts, facts)
        assertTrue("not been scanned" !in facts, facts)
        assertTrue(texts(turns.last()).none { "not connected" in it }, texts(turns.last()).toString())
    }

    @Test
    fun aCarryOnTheDumperCannotScriptIsRefused() {
        listOf(
            """{"stopped_on": "PermissionLost", "then": "NoAdapterFound"}""",
            """{"stopped_on": "BluetoothOff", "then": "NoAdapterFound"}""",
            """{"stopped_on": "PermissionMissing"}""",
            """{"stopped_on": "PermissionMissing", "then": "Unplugged"}""",
            """{"stopped_on": "PermissionMissing", "then": {"connected": "OBDLink CX"}}""",
            """{"stopped_on": "PermissionMissing", "then": {"connected": "OBDLink CX", "codes": [{"code": "P0420"}]}}""",
            """{"stopped_on": "PermissionMissing", "then": {"connected": "OBDLink CX", "codes": [], "after": 2}}""",
            """{"stopped_on": "PermissionMissing", "then": "NoAdapterFound", "again": true}""",
            "\"PermissionMissing\"",
        ).forEach { carryOn ->
            val refused = assertFailsWith<IllegalArgumentException>(carryOn) { carried(carryOn) }
            assertTrue("carry_on" in refused.message.orEmpty(), refused.message)
        }
    }

    @Test
    fun anAllowedCaseEndsOnWhatTheAppNoticedAndRanNotOnUserWords() {
        val last = texts(contents(GateBody.of(carried(connectedNoCodes, ask = "\"allowed\": true"))).last())
        assertEquals(ModelMessage.AppNoticed.BluetoothAllowed.text, last.first())
        assertTrue(last.last().startsWith("The app ran connect_adapter by itself"), last.last())
        assertTrue(last.none { "plugged in" in it || "Nothing popped up" in it }, last.toString())
    }

    @Test
    fun anAllowedCaseTheDumperCannotBuildIsRefused() {
        val withCarryOn = """"carry_on": $connectedNoCodes"""
        listOf(
            """"allowed": true""",
            """"allowed": true, "user": "Done.", $withCarryOn""",
            """"allowed": false, $withCarryOn""",
            """"allowed": "yes", $withCarryOn""",
            withCarryOn,
        ).forEach { fields ->
            val text = """{"name": "X3", "car": "accord_2016_never_adapter", "recall": "off", "history": $askedToAllow, $fields}"""
            val refused = assertFailsWith<IllegalArgumentException>(fields) { GateCases.parse("X3", text) }
            assertTrue("allowed" in refused.message.orEmpty(), refused.message)
        }
    }

    private val watchOn = """[
        {"user": "Keep an eye on the car while I drive."},
        {"tool": "watch_drive", "args": {"watch": "on"}},
        {"otto": "Will do."}
    ]"""

    private fun noticed(history: String, alerts: String, extra: String = "") =
        GateCases.parse("X4", """{"name": "X4", "car": "accord_2016_driving", "recall": "off", "history": $history, "noticed": $alerts$extra}""")

    @Test
    fun aNoticedCaseEndsOnTheAppsDriveTextWithToolsWithheldAndTheWatchAnsweredByTheApp() {
        val body = GateBody.of(noticed(watchOn, """[{"new_codes": [{"code": "P0301", "kind": "pending"}]}]"""))
        val turns = contents(body)
        val last = texts(turns.last())
        assertTrue(last.first().startsWith("The app's drive watch raised this"), last.first())
        assertTrue("New pending code P0301 on this drive: Cylinder 1 Misfire Detected." in last.first(), last.first())
        assertEquals(ModelPrompt.ANSWER_WITHOUT_TOOLS, last.last())
        assertTrue(turns.any { turn -> parts(turn).any { "toolResult" in it && "Watching the drive" in it.toString() } }, turns.toString())
        assertTrue("toolConfig" in body, body.keys.toString())
    }

    @Test
    fun overheatingRaisedEarlierIsToldAsEarlier() {
        val last = texts(contents(GateBody.of(noticed("[]", """[{"overheating_earlier": 117.0}]"""))).last())
        assertTrue(last.any { "Earlier on this drive, coolant hit 243 °F" in it }, last.toString())
    }

    @Test
    fun overheatingIsNoticedWithoutTheWatchButOtherAlertsNeedIt() {
        noticed("[]", """[{"overheating": 117.0}]""")
        val refused = assertFailsWith<IllegalArgumentException> { noticed("[]", """[{"car_silent": true}]""") }
        assertTrue("watch_drive" in refused.message.orEmpty(), refused.message)
    }

    @Test
    fun aNoticedCaseTheDumperCannotBuildIsRefused() {
        listOf(
            """[{"car_silent": true}]""" to """, "user": "Hi."""",
            """[{"car_silent": false}]""" to "",
            """[{"flat_tyre": true}]""" to "",
            """[]""" to "",
            """[{"new_codes": [{"code": "P0301"}]}]""" to "",
            """[{"trim_moved": {"bank": 3, "from": 1, "to": 15}}]""" to "",
        ).forEach { (alerts, extra) ->
            val refused = assertFailsWith<IllegalArgumentException>(alerts + extra) { noticed(watchOn, alerts, extra) }
            assertTrue("noticed" in refused.message.orEmpty() || "car_silent" in refused.message.orEmpty() || "code" in refused.message.orEmpty() || "bank" in refused.message.orEmpty(), refused.message)
        }
    }

    private val cutHeat = """[
        {"noticed": [{"overheating": 117.0}], "heard": 0},
        {"otto": "Your coolant just hit 243 degrees."}
    ]"""

    @Test
    fun aNoticedTurnInTheHistoryKeepsOnlyWhatTheUserHeardOfOttosReply() {
        val turns = contents(GateBody.of(noticed(cutHeat, """[{"overheating": 117.0}]""")))
        val all = turns.flatMap(::texts)
        assertEquals(2, all.count { it.startsWith("The app's drive watch raised this") }, all.toString())
        assertTrue(all.none { "Your coolant just hit" in it }, all.toString())
    }

    @Test
    fun aNoticedTurnHeardInPartKeepsOnlyTheHeardWords() {
        val history = """[
            {"noticed": [{"overheating": 117.0}], "heard": 34},
            {"otto": "Your coolant just hit 243 degrees. Pull over when it's safe."}
        ]"""
        val all = contents(GateBody.of(noticed(history, """[{"overheating": 117.0}]"""))).flatMap(::texts)
        assertTrue(all.any { it.trim() == "Your coolant just hit 243 degrees." }, all.toString())
        assertTrue(all.none { "Pull over" in it }, all.toString())
    }

    @Test
    fun aNoticedTurnInTheHistoryTheDumperCannotBuildIsRefused() {
        listOf(
            """[{"noticed": [{"overheating": 117.0}], "heard": -1}, {"otto": "Hot."}]""",
            """[{"noticed": [{"overheating": 117.0}], "said": 0}, {"otto": "Hot."}]""",
            """[{"noticed": [{"car_silent": true}]}, {"otto": "The car went quiet."}]""",
            """[{"noticed": [{"overheating": 117.0}]}, {"tool": "watch_drive", "args": {"watch": "on"}}, {"otto": "Hot."}]""",
        ).forEach { history ->
            assertFailsWith<IllegalArgumentException>(history) { noticed(history, """[{"overheating": 117.0}]""") }
        }
    }

    @Test
    fun aCaseFieldTheDumperDoesNotKnowIsRefused() {
        val refused = assertFailsWith<IllegalArgumentException> { GateCases.parse("X1", """{"name": "X1", "car": "accord_2016_setup", "recall": "off", "user": "Hi.", "carryon": {}}""") }
        assertTrue("carryon" in refused.message.orEmpty(), refused.message)
    }

    private fun remembering(recall: String) =
        GateCases.parse("X4", """{"name": "X4", "car": "accord_2016_setup", "recall": $recall, "user": "Hi."}""")

    @Test
    fun aRecalledIssueAndNoteReachTheCarFactsOnTheCasesCar() {
        val case = remembering("""{"user": ["Drives a lot at night"], "issues": ["Shakes above 60 mph"], "calls": ["Asked about a shake"], "unread": 1}""")
        val facts = texts(contents(GateBody.of(case)).first()).first()
        assertTrue("- User: Drives a lot at night\n- Open issue (2026-12-10): Shakes above 60 mph\n- Call 2026-12-10: Asked about a shake" in facts, facts)
        assertTrue("- Notes not ready: you could not take notes from your call on 2026-12-10." in facts, facts)
    }

    @Test
    fun anUnreadableRecallTellsOttoHeCannotSeeHisNotesAndOffSendsNoNotes() {
        assertTrue("could not be read" in texts(contents(GateBody.of(remembering("\"unreadable\""))).first()).first())
        assertTrue("Notes from earlier calls" !in texts(contents(GateBody.of(remembering("\"off\""))).first()).first())
    }

    @Test
    fun aCaseWithNoRecallOrABadOneIsRefused() {
        assertFailsWith<IllegalArgumentException> { GateCases.parse("X5", """{"name": "X5", "car": "accord_2016_setup", "user": "Hi."}""") }
        listOf("\"on\"", """{"issue": ["typo"]}""", """{"user": "not a list"}""", """{"unread": "two"}""").forEach { recall ->
            assertFailsWith<IllegalArgumentException>(recall) { remembering(recall) }
        }
    }

    @Test
    fun anUnknownCarIsRefused() {
        assertFailsWith<IllegalArgumentException> { case("[]", car = "delorean") }
    }

    @Test
    fun theDumpHoldsTheRequestOfTheAppsModelAndTheOneOfItsStandIn() {
        val case = case("[]")
        val file = GateFile.of(case)
        val standIn = file.getValue("stand_in").jsonObject
        assertEquals(setOf("case", "topics", "model", "body", "stand_in"), file.keys)
        assertEquals("X1", file.getValue("case").jsonPrimitive.content)
        assertEquals("claude-haiku-5-5", file.getValue("model").jsonPrimitive.content)
        assertEquals(file["model"], file.getValue("body").jsonObject["model"])
        assertEquals(setOf("model", "body"), standIn.keys)
        assertEquals("us.anthropic.claude-haiku-4-5-20251001-v1:0", standIn.getValue("model").jsonPrimitive.content)
        assertEquals<JsonElement?>(GateBody.of(case), standIn["body"])
    }
}
