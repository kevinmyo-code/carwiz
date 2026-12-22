package app.otto.garage

import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals

private const val OPEN = """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Open"}"""
private const val FIX = """"fix":{"item":"OilChange","source":"App","doneOn":"2026-03-20"},"fixKind":"vacuum_leak""""
private const val FIXED = """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Fixed",$FIX}"""
private const val CONFIRMED = """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Confirmed",$FIX,"endedAt":20,"proof":"Scan"}"""
private const val FAILED = """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Failed",$FIX,"endedAt":20,"codesBack":["P0171"],"proof":"Scan"}"""

class PartMergingTest {
    private val introduced = partKey("introduced")
    private val synced = SyncedPhone().synced

    private fun assertMerged(expected: String, older: String, newer: String, vararg names: String) {
        val key = carKey("civic", *names)
        fun json(text: String) = parts(key to text).getValue(key)
        assertEquals(json(expected), synced.merge(key, json(older), json(newer)))
    }

    @Test
    fun theNewerVinWinsAndAKnownOneWinsOverNone() {
        val civic = """{"vin":"${civicVin.value}"}"""
        val corolla = """{"vin":"${corollaVin.value}"}"""
        assertMerged(corolla, older = civic, newer = corolla)
        assertMerged(civic, older = corolla, newer = civic)
        assertMerged(civic, older = civic, newer = "{}")
        assertMerged(civic, older = "{}", newer = civic)
        assertMerged("{}", older = "{}", newer = "{}")
    }

    @Test
    fun aNameTheUserTypedWinsOverOneThatOttoMadeAndOtherwiseTheNewerWins() {
        val typed = """{"name":"Track car"}"""
        val typedToo = """{"name":"Mum's"}"""
        val made = """{"name":"2016 Honda Civic","byOtto":true}"""
        val madeToo = """{"name":"Honda Civic","byOtto":true}"""
        assertMerged(typed, older = typed, newer = made, "name")
        assertMerged(typed, older = made, newer = typed, "name")
        assertMerged(typedToo, older = typed, newer = typedToo, "name")
        assertMerged(typed, older = typedToo, newer = typed, "name")
        assertMerged(madeToo, older = made, newer = madeToo, "name")
        assertMerged(made, older = madeToo, newer = made, "name")
    }

    @Test
    fun theNewerToldDetailWins() {
        listOf(
            Triple("make", """{"make":"Honda"}""", """{"make":"Toyota"}"""),
            Triple("model", """{"model":"Civic"}""", """{"model":"Corolla"}"""),
            Triple("year", """{"year":2016}""", """{"year":2018}"""),
            Triple("engine", """{"liters":1.5,"cylinders":4}""", """{"electricMotor":true}"""),
            Triple("engine", """{"liters":1.5,"cylinders":4}""", """{"liters":2.0}"""),
            Triple("fuel", """{"fuel":"Gasoline"}""", """{"fuel":"Hybrid"}"""),
            Triple("build", """{"build":{"trim":"EX-T"}}""", """{"build":{"trim":"LX"}}"""),
        ).forEach { (field, one, two) ->
            assertMerged(two, older = one, newer = two, "told", field)
            assertMerged(one, older = two, newer = one, "told", field)
        }
    }

    @Test
    fun anEngineAndABuildFillTheirBlanksFromTheOlderOne() {
        val engine = """{"liters":1.5,"cylinders":4,"engineCode":"L15B7"}"""
        val sameEngine = """{"liters":1.5,"engineCode":"L15BE","induction":"Turbocharged"}"""
        assertMerged("""{"liters":1.5,"cylinders":4,"engineCode":"L15BE","induction":"Turbocharged"}""", older = engine, newer = sameEngine, "told", "engine")
        assertMerged("""{"liters":1.5,"cylinders":4,"engineCode":"L15B7","induction":"Turbocharged"}""", older = sameEngine, newer = engine, "told", "engine")
        val trim = """{"build":{"trim":"EX-T","body":"Sedan"}}"""
        val drive = """{"build":{"trim":"LX","drive":"FrontWheel"}}"""
        assertMerged("""{"build":{"trim":"LX","body":"Sedan","drive":"FrontWheel"}}""", older = trim, newer = drive, "told", "build")
        assertMerged("""{"build":{"trim":"EX-T","body":"Sedan","drive":"FrontWheel"}}""", older = drive, newer = trim, "told", "build")
    }

    @Test
    fun theLaterTimeWinsWhicheverSideHasIt() {
        listOf(arrayOf("notKnown", "Fuel"), arrayOf("serviceNotKnown", "OilChange"), arrayOf("quickCheck")).forEach { names ->
            assertMerged("""{"at":9}""", older = """{"at":5}""", newer = """{"at":9}""", *names)
            assertMerged("""{"at":9}""", older = """{"at":9}""", newer = """{"at":5}""", *names)
        }
    }

    @Test
    fun theBuildSheetGivenLaterWinsWholeWhicheverSideHasIt() {
        val first = """{"givenAt":5,"options":[{"code":"688","name":"Harman Kardon"},{"name":"Sunroof"}]}"""
        val second = """{"givenAt":9,"options":[{"name":"Tow package"}]}"""
        assertMerged(second, older = first, newer = second, "buildSheet")
        assertMerged(second, older = second, newer = first, "buildSheet")
    }

    @Test
    fun theNewerIntervalWinsWhole() {
        assertMerged("""{"months":9}""", older = """{"miles":3000}""", newer = """{"months":9}""", "interval", "OilChange")
        assertMerged("""{"miles":3000}""", older = """{"months":9}""", newer = """{"miles":3000}""", "interval", "OilChange")
    }

    @Test
    fun theLargerCountOfEqualEntriesWinsWhicheverSideHasIt() {
        val entry = """{"item":"OilChange","source":"App","doneOn":"2026-03-20"}"""
        val one = """{"entry":$entry}"""
        val three = """{"entry":$entry,"copies":3}"""
        assertMerged(three, older = one, newer = three, "entry", entry)
        assertMerged(three, older = three, newer = one, "entry", entry)
        assertMerged(one, older = one, newer = one, "entry", entry)
    }

    @Test
    fun theSideThatWinsKeepsAFieldFromANewerApp() {
        val newerApp = """{"name":"Track car","colour":"red"}"""
        assertMerged(newerApp, older = """{"name":"Mum's"}""", newer = newerApp, "name")
        assertMerged(newerApp, older = newerApp, newer = """{"name":"Honda","byOtto":true}""", "name")
    }

    @Test
    fun ofTwoReadingsFromOneSourceTheLaterOneStaysAndTheNewerSideOnATie() {
        val early = """{"miles":100,"at":10}"""
        val late = """{"miles":102,"at":30}"""
        val corrected = """{"miles":61,"at":10}"""
        for (source in listOf("told", "car")) {
            assertMerged(late, older = early, newer = late, "odometer", source)
            assertMerged(late, older = late, newer = early, "odometer", source)
            assertMerged(corrected, older = early, newer = corrected, "odometer", source)
        }
    }

    @Test
    fun aConflictThatTheUserConfirmedOnOnePhoneIsConfirmedUntilTheCarReadsSomethingElse() {
        val reading = """{"miles":12000,"at":20}"""
        val confirmed = """{"miles":12000,"at":20,"conflictConfirmed":true}"""
        val later = """{"miles":12010,"at":30}"""
        val laterConfirmed = """{"miles":12010,"at":30,"conflictConfirmed":true}"""
        assertMerged(confirmed, older = confirmed, newer = reading, "odometer", "car")
        assertMerged(confirmed, older = reading, newer = confirmed, "odometer", "car")
        assertMerged(later, older = confirmed, newer = later, "odometer", "car")
        assertMerged(later, older = later, newer = confirmed, "odometer", "car")
        assertMerged(laterConfirmed, older = reading, newer = laterConfirmed, "odometer", "car")
    }

    @Test
    fun theDiagnosisThatGotFurtherWinsAndTheNewerOnATie() {
        val ladder = listOf(OPEN, FIXED, CONFIRMED)
        ladder.forEachIndexed { step, further ->
            ladder.take(step).forEach { behind ->
                assertMerged(further, older = behind, newer = further, "diagnosis", "9")
                assertMerged(further, older = further, newer = behind, "diagnosis", "9")
            }
        }
        assertMerged(FAILED, older = CONFIRMED, newer = FAILED, "diagnosis", "9")
        assertMerged(CONFIRMED, older = FAILED, newer = CONFIRMED, "diagnosis", "9")
    }

    @Test
    fun ofTwoJudgementsOfOneRepairTheEarlierOneStands() {
        val confirmedLater = CONFIRMED.replace("\"endedAt\":20", "\"endedAt\":21")
        val failedLater = FAILED.replace("\"endedAt\":20", "\"endedAt\":21")
        for ((first, later) in listOf(FAILED to confirmedLater, CONFIRMED to failedLater)) {
            assertMerged(first, older = first, newer = later, "diagnosis", "9")
            assertMerged(first, older = later, newer = first, "diagnosis", "9")
        }
    }

    @Test
    fun ofTwoRepairsTheOneWithTheLaterAnswerStandsAndOttoKnowsWhenItAskedOnEitherPhone() {
        fun fixed(vararg more: String) = listOf(FIXED.dropLast(1), *more).joinToString(",", postfix = "}")
        fun answered(at: Int) = """"answer":{"worked":"not_sure","at":$at,"by":"voice"}"""
        val told = """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Fixed","fixKind":"maf_sensor","fixToldAt":12,${answered(12)}}"""
        assertMerged(told, older = fixed(answered(11)), newer = told, "diagnosis", "9")
        assertMerged(told, older = told, newer = fixed(answered(11)), "diagnosis", "9")
        assertMerged(told, older = told, newer = FIXED, "diagnosis", "9")
        val asked = fixed(""""asks":[10,14]""")
        assertMerged(fixed(answered(13), """"asks":[10,12,14]"""), older = asked, newer = fixed(answered(13), """"asks":[10,12]"""), "diagnosis", "9")
        assertMerged(fixed(answered(13), """"asks":[10,12,14]"""), older = fixed(answered(13), """"asks":[10,12]"""), newer = asked, "diagnosis", "9")
        assertMerged(CONFIRMED, older = asked, newer = CONFIRMED, "diagnosis", "9")
    }

    @Test
    fun aRepairThatBothPhonesSawHoldKeepsTheEarlierTimeAndTheFinishedMonitorsOfEither() {
        fun confirmed(at: Int, more: String = "") = CONFIRMED.replace("\"endedAt\":20", "\"endedAt\":$at").replace("\"Scan\"}", "\"Scan\"$more}")
        val finished = ""","monitorsFinished":true"""
        assertMerged(confirmed(20, finished), older = confirmed(20), newer = confirmed(24, finished), "diagnosis", "9")
        assertMerged(confirmed(20, finished), older = confirmed(24, finished), newer = confirmed(20), "diagnosis", "9")
        assertMerged(confirmed(20, finished), older = confirmed(20, finished), newer = confirmed(24), "diagnosis", "9")
        assertMerged(FAILED, older = confirmed(24, finished), newer = FAILED, "diagnosis", "9")
    }

    @Test
    fun theEvidenceOfACaseGoesWithTheStateThatStands() {
        fun String.with(evidence: String) = "${dropLast(1)},\"evidence\":$evidence}"
        val open = OPEN.with("""{"before":{"asOf":9,"stored":["P0171"]}}""")
        val confirmed = CONFIRMED.with("""{"before":{"asOf":9,"stored":["P0171"]},"after":{"asOf":20,"stored":[]}}""")
        assertMerged(confirmed, older = open, newer = confirmed, "diagnosis", "9")
        assertMerged(confirmed, older = confirmed, newer = open, "diagnosis", "9")
        assertMerged(FAILED, older = open, newer = FAILED, "diagnosis", "9")
    }

    @Test
    fun aPieceThatDoesNotChangeOnceSavedIsTheNewerOne() {
        val cleared = """{"at":9,"before":["P0171"],"end":"Cleared"}"""
        val unconfirmed = """{"at":9,"before":["P0171"],"end":"Unconfirmed"}"""
        assertMerged(unconfirmed, older = cleared, newer = unconfirmed, "clear", "9")
        assertMerged(cleared, older = unconfirmed, newer = cleared, "clear", "9")
        val scan = """{"at":9,"vin":{"failure":"NoData"},"stored":{"value":[]},"pending":{"value":[]},"permanent":{"value":[]},"readiness":{"failure":"NoData"}}"""
        val codes = scan.replace(""""stored":{"value":[]}""", """"stored":{"value":["P0171"]}""")
        assertMerged(codes, older = scan, newer = codes, "scan", "9")
        assertMerged(scan, older = codes, newer = scan, "scan", "9")
        val yes = parts(introduced to "true").getValue(introduced)
        assertEquals(yes, synced.merge(introduced, yes, yes))
    }
}
