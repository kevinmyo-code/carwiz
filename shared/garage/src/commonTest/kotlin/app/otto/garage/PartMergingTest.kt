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
    fun theNewerNameAndVinWinAndAKnownOneWinsOverNone() {
        val civic = """{"name":"Civic","vin":"${civicVin.value}"}"""
        val corolla = """{"name":"Corolla","vin":"${corollaVin.value}"}"""
        assertMerged(corolla, older = civic, newer = corolla)
        assertMerged(civic, older = corolla, newer = civic)
        assertMerged("""{"name":"Mum's","vin":"${civicVin.value}"}""", older = civic, newer = """{"name":"Mum's"}""")
        assertMerged(civic, older = """{"name":"Mum's"}""", newer = civic)
        assertMerged("""{"name":"Civic"}""", older = """{"name":"Civic"}""", newer = """{"name":"New car"}""")
        assertMerged("""{"name":"Civic"}""", older = """{"name":"New car"}""", newer = """{"name":"Civic"}""")
        assertMerged("""{"name":"New car"}""", older = """{"name":"New car"}""", newer = """{"name":"New car"}""")
    }

    @Test
    fun detailsJoinAndWhatIsNowToldIsNoLongerNotKnown() {
        val one = """{"told":{"make":"Honda","year":2016},"notKnown":{"Fuel":5,"Engine":9,"Odometer":4}}"""
        val two = """{"told":{"make":"HONDA","fuel":"Gasoline"},"notKnown":{"Year":7,"Engine":8,"Model":3}}"""
        val notKnown = """"notKnown":{"Engine":9,"Odometer":4,"Model":3}"""
        assertMerged("""{"told":{"make":"HONDA","year":2016,"fuel":"Gasoline"},$notKnown}""", older = one, newer = two, "details")
        assertMerged("""{"told":{"make":"Honda","year":2016,"fuel":"Gasoline"},$notKnown}""", older = two, newer = one, "details")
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
    fun upkeepKeepsTheNewerIntervalsAndTheLatestTimes() {
        val one = """{"notKnown":{"OilChange":5,"BrakePads":9},"offeredAt":7,"intervals":{"OilChange":{"miles":3000},"BrakePads":{"months":9}}}"""
        val two = """{"notKnown":{"OilChange":6},"offeredAt":4,"intervals":{"OilChange":{"miles":4000},"TireRotation":{"months":5}}}"""
        val times = """"notKnown":{"OilChange":6,"BrakePads":9},"offeredAt":7"""
        val others = """"BrakePads":{"months":9},"TireRotation":{"months":5}"""
        assertMerged("""{$times,"intervals":{"OilChange":{"miles":4000},$others}}""", older = one, newer = two, "upkeep")
        assertMerged("""{$times,"intervals":{"OilChange":{"miles":3000},$others}}""", older = two, newer = one, "upkeep")
        assertMerged("""{"offeredAt":7}""", older = """{"offeredAt":7}""", newer = """{"offeredAt":7}""", "upkeep")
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
        val entry = """{"item":"OilChange","source":"App","doneOn":"2026-03-20"}"""
        assertMerged(entry, older = entry, newer = entry, "entry", entry)
        val yes = parts(introduced to "true").getValue(introduced)
        assertEquals(yes, synced.merge(introduced, yes, yes))
    }
}
