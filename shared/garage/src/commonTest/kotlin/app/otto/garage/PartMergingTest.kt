package app.otto.garage

import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals

private const val OPEN = """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Open"}"""
private const val FIX = """"fix":{"item":"OilChange","source":"App","doneOn":"2026-03-20"},"fixKind":"vacuum_leak""""
private const val FIXED = """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Fixed",$FIX}"""
private const val CONFIRMED = """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Confirmed",$FIX,"endedAt":20}"""
private const val FAILED = """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Failed",$FIX,"endedAt":20,"codesBack":["P0171"]}"""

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
    fun eachSourceKeepsItsLatestReadingWhicheverSideHasIt() {
        val one = """{"told":{"miles":100,"at":10},"car":{"miles":104,"at":40}}"""
        val two = """{"told":{"miles":102,"at":30},"car":{"miles":101,"at":20}}"""
        val both = """{"told":{"miles":102,"at":30},"car":{"miles":104,"at":40}}"""
        assertMerged(both, older = one, newer = two, "odometer")
        assertMerged(both, older = two, newer = one, "odometer")
        assertMerged(both, older = """{"told":{"miles":102,"at":30}}""", newer = """{"car":{"miles":104,"at":40}}""", "odometer")
        assertMerged("""{"told":{"miles":7,"at":5}}""", older = """{"told":{"miles":9,"at":5}}""", newer = """{"told":{"miles":7,"at":5}}""", "odometer")
    }

    @Test
    fun aConfirmedConflictIsAskedAgainOnlyWhenTheReadingsAreNotTheSame() {
        val conflict = """"told":{"miles":58000,"at":10},"car":{"miles":12000,"at":20}"""
        val laterCar = """"told":{"miles":58000,"at":10},"car":{"miles":12010,"at":30}"""
        assertMerged("{$conflict,\"conflictConfirmed\":true}", older = "{$conflict,\"conflictConfirmed\":true}", newer = "{$conflict}", "odometer")
        assertMerged("{$conflict,\"conflictConfirmed\":true}", older = "{$conflict}", newer = "{$conflict,\"conflictConfirmed\":true}", "odometer")
        assertMerged("{$laterCar}", older = "{$conflict,\"conflictConfirmed\":true}", newer = "{$laterCar}", "odometer")
        assertMerged("{$laterCar}", older = "{$laterCar}", newer = "{$conflict,\"conflictConfirmed\":true}", "odometer")
        assertMerged("{$laterCar,\"conflictConfirmed\":true}", older = "{$conflict}", newer = "{$laterCar,\"conflictConfirmed\":true}", "odometer")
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
