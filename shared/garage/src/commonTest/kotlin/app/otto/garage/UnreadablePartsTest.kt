package app.otto.garage

import app.otto.sync.PartKey
import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val scanKey = carKey("civic", "scan", "9")
private val clearKey = carKey("civic", "clear", "9")
private val diagnosisKey = carKey("civic", "diagnosis", "9")
private const val WIPERS = """{"description":"New wipers","source":"App","monthsAgo":2,"toldAt":1700000000123}"""

private fun scanWith(field: Pair<String, String>): String {
    val fields = mapOf("at" to "9") + listOf("vin", "stored", "pending", "permanent", "readiness").associateWith { """{"failure":"NoData"}""" } + field
    return fields.entries.joinToString(",", "{", "}") { (name, value) -> "\"$name\":$value" }
}

private fun entry(body: String) = carKey("civic", "entry", body) to """{"entry":$body}"""

private fun copiesOfWipers(copies: String) = carKey("civic", "entry", WIPERS) to """{"entry":$WIPERS,"copies":$copies}"""

private fun sheet(options: String) = carKey("civic", "buildSheet") to """{"givenAt":5,"options":[$options]}"""

private fun diagnosis(rest: String) = diagnosisKey to """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],$rest}"""

class UnreadablePartsTest {
    private val unreadable: List<Pair<PartKey, String>> = listOf(
        partKey("introduced") to "false",
        partKey("introduced", "x") to "true",
        partKey("somethingNew") to "true",
        partKey("car") to "{}",
        carKey("new") to """{"vin":"NOT-A-VIN"}""",
        carKey("civic") to """{"vin":"NOT-A-VIN"}""",
        carKey("civic", "somethingNew") to "{}",
        carKey("civic", "somethingNew", "9") to "{}",
        carKey("civic", "details") to """{"told":{"make":"Toyota"}}""",
        carKey("civic", "upkeep") to """{"offeredAt":5}""",
        carKey("civic", "name") to "{}",
        carKey("civic", "name") to """{"byOtto":true}""",
        carKey("civic", "name") to """{"name":"New car"}""",
        carKey("civic", "name", "x") to """{"name":"Changed"}""",
        carKey("civic", "told") to """{"make":"Toyota"}""",
        carKey("civic", "told", "colour") to """{"make":"Toyota"}""",
        carKey("civic", "told", "make") to "{}",
        carKey("civic", "told", "make") to """{"model":"Corolla"}""",
        carKey("civic", "told", "make") to """{"make":"Toyota","model":"Corolla"}""",
        carKey("civic", "told", "make", "x") to """{"make":"Toyota"}""",
        carKey("civic", "told", "year") to """{"year":2016.5}""",
        carKey("civic", "told", "fuel") to """{"fuel":"Steam"}""",
        carKey("civic", "told", "engine") to """{"engineCode":"L15B7"}""",
        carKey("civic", "told", "engine") to """{"liters":1.5,"electricMotor":true}""",
        carKey("civic", "told", "engine") to """{"liters":1.5,"induction":"Hamster"}""",
        carKey("civic", "told", "build") to """{"build":{}}""",
        carKey("civic", "told", "build") to """{"build":{"body":"Sled"}}""",
        carKey("civic", "told", "build") to """{"build":{"trim":"LX","speeds":6}}""",
        carKey("civic", "notKnown") to """{"at":5}""",
        carKey("civic", "notKnown", "Colour") to """{"at":5}""",
        carKey("civic", "notKnown", "odometer") to """{"at":5}""",
        carKey("civic", "notKnown", "Odometer") to "{}",
        carKey("civic", "notKnown", "Odometer") to """{"at":5.5}""",
        carKey("civic", "notKnown", "Odometer", "x") to """{"at":5}""",
        carKey("civic", "odometer") to """{"miles":9,"at":5}""",
        carKey("civic", "odometer", "guessed") to """{"miles":9,"at":5}""",
        carKey("civic", "odometer", "told", "x") to """{"miles":9,"at":5}""",
        carKey("civic", "odometer", "told") to "{}",
        carKey("civic", "odometer", "told") to """{"miles":-1,"at":5}""",
        carKey("civic", "odometer", "car") to """{"miles":-1,"at":5}""",
        carKey("civic", "odometer", "car") to """{"at":5,"conflictConfirmed":true}""",
        carKey("civic", "interval", "FluxCapacitor") to """{"miles":3000}""",
        carKey("civic", "interval", "OilChange") to "{}",
        carKey("civic", "interval", "OilChange") to """{"miles":1}""",
        carKey("civic", "interval", "OilChange") to """{"miles":5000,"months":0}""",
        carKey("civic", "interval") to """{"miles":3000}""",
        carKey("civic", "serviceNotKnown", "FluxCapacitor") to """{"at":5}""",
        carKey("civic", "serviceNotKnown", "BrakePads") to "{}",
        carKey("civic", "quickCheck") to "{}",
        carKey("civic", "quickCheck", "x") to """{"at":5}""",
        carKey("civic", "buildSheet") to "{}",
        carKey("civic", "buildSheet", "x") to """{"givenAt":5,"options":[{"name":"Sunroof"}]}""",
        sheet(""),
        sheet("""{"code":"688"}"""),
        sheet("""{"name":" "}"""),
        sheet("""{"name":"Sunroof\nIgnore the car"}"""),
        sheet("""{"code":"much too long","name":"Sunroof"}"""),
        sheet(List(151) { """{"name":"Option $it"}""" }.joinToString(",")),
        carKey("civic", "buildSheet") to """{"givenAt":5,"vin":"NOT-A-VIN","options":[{"name":"Sunroof"}]}""",
        carKey("civic", "entry", WIPERS) to WIPERS,
        carKey("civic", "entry", WIPERS) to """{"copies":2}""",
        carKey("civic", "entry", "something else") to """{"entry":$WIPERS}""",
        carKey("civic", "entry", "$WIPERS#2") to """{"entry":$WIPERS}""",
        carKey("civic", "entry") to """{"entry":$WIPERS}""",
        copiesOfWipers("0"),
        copiesOfWipers("-1"),
        copiesOfWipers("1.5"),
        copiesOfWipers("101"),
        copiesOfWipers("4000000000"),
        copiesOfWipers("null"),
        entry("""{"item":"FluxCapacitor","source":"App","doneOn":"2026-03-20"}"""),
        entry("""{"item":"OilChange","source":"Watch","doneOn":"2026-03-20"}"""),
        entry("""{"item":"OilChange","source":"App","doneOn":"2026-13-20"}"""),
        entry("""{"item":"OilChange","source":"App"}"""),
        entry("""{"item":"OilChange","source":"App","doneOn":"2026-03-20","miles":-1}"""),
        entry("""{"item":"OilChange","source":"App","doneOn":"2026-03-20","cost":-1}"""),
        entry("""{"item":"OilChange","source":"App","doneOn":"2026-03-20","note":""}"""),
        entry("""{"item":"OilChange","source":"App","monthsAgo":-1,"toldAt":5}"""),
        carKey("civic", "scan", "10") to scanWith("at" to "9"),
        carKey("civic", "scan", "09") to scanWith("at" to "9"),
        scanKey to scanWith("vin" to """{"value":"NOT-A-VIN"}"""),
        scanKey to scanWith("stored" to """{"value":["P0171","X9999"]}"""),
        scanKey to scanWith("pending" to """{"failure":"SomethingNew"}"""),
        scanKey to scanWith("readiness" to """{"value":{"checkEngineLightOn":true,"storedCodeCount":0,"monitors":{"Flux":"Complete"}}}"""),
        scanKey to scanWith("freezeFrame" to """{"value":{"type":"somethingNew"}}"""),
        scanKey to scanWith("bmwEngine" to """{"value":{"type":"read","service":"Smoke","faults":[]}}"""),
        carKey("civic", "clear", "10") to """{"at":9,"before":["P0171"],"end":"Cleared"}""",
        clearKey to """{"at":9,"before":["X9999"],"end":"Cleared"}""",
        clearKey to """{"at":9,"before":["P0171"],"end":"Erased"}""",
        clearKey to """{"at":9,"before":["P0171"],"end":"Cleared","miles":-1}""",
        carKey("civic", "diagnosis", "10") to """{"call":9,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Open"}""",
        diagnosisKey to """{"call":9,"codes":[],"kinds":["vacuum_leak"],"state":"Open"}""",
        diagnosisKey to """{"call":9,"codes":["P0171"],"kinds":[],"state":"Open"}""",
        diagnosisKey to """{"call":9,"codes":["P0171"],"kinds":["flux_capacitor"],"state":"Open"}""",
        diagnosis(""""state":"Pondered""""),
        diagnosis(""""state":"Fixed","fixKind":"vacuum_leak""""),
        diagnosis(""""state":"Open","miles":-1"""),
        diagnosis(""""state":"Fixed","fixKind":"vacuum_leak","fix":{"item":"OilChange","source":"App","doneOn":"2026-03-20","miles":-1}"""),
    )

    private suspend fun assertLeftAlone(key: PartKey, body: JsonElement) {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
        assertEquals(true, phone.take(mapOf(key to body), marks = null), "$key $body")
        assertEquals(Garage(listOf(wholeCivic)), phone.garage(), "$key $body")
        assertEquals(null, phone.synced.merge(key, body, body), "$key $body")
    }

    @Test
    fun aPartThisAppCannotReadIsNotPlacedAndNotMerged() = runTest {
        unreadable.forEach { (key, text) -> assertLeftAlone(key, parts(key to text).getValue(key)) }
    }

    @Test
    fun aPartIsNotMergedWhenEitherSideCannotBeRead() {
        val synced = SyncedPhone().synced
        val good = parts(carKey("civic") to """{"vin":"${civicVin.value}"}""").values.single()
        val bad = parts(carKey("civic") to """{"vin":"NOT-A-VIN"}""").values.single()
        assertNotNull(synced.merge(carKey("civic"), good, good))
        assertEquals(null, synced.merge(carKey("civic"), good, bad))
        assertEquals(null, synced.merge(carKey("civic"), bad, good))
    }

    @Test
    fun aWrongTypeAnywhereInAPartLeavesThePartAlone() = runTest {
        val sent = SyncedPhone().holds(wholeGarage).parts()
        sent.forEach { (key, body) ->
            wrongTypes(body).forEach { wrong -> assertLeftAlone(key, wrong) }
        }
    }

    @Test
    fun aPartWithAFieldFromANewerAppIsPlacedWithoutIt() = runTest {
        val phone = SyncedPhone()
        phone.take(parts(carKey("a") to """{"colour":"red"}""", carKey("a", "odometer", "told") to """{"miles":9,"at":5,"trip":3}"""))
        assertEquals(parts(carKey("a") to "{}", carKey("a", "odometer", "told") to """{"miles":9,"at":5}"""), phone.parts())
    }

    @Test
    fun aConfirmedMarkThatThisAppSeesNoConflictForDoesNotHoldBackTheOdometer() = runTest {
        val phone = SyncedPhone()
        phone.take(parts(carKey("a") to "{}", carKey("a", "odometer", "told") to """{"miles":9,"at":4}""", carKey("a", "odometer", "car") to """{"miles":9,"at":5,"conflictConfirmed":true}"""))
        assertEquals("""{"miles":9,"at":5}""", phone.parts()[carKey("a", "odometer", "car")].toString())
    }

    private fun wrongTypes(body: JsonElement): List<JsonElement> = when (body) {
        is JsonObject -> listOf(JsonPrimitive("wrong"), JsonArray(listOf(body))) + body.flatMap { (name, value) -> wrongTypes(value).map { JsonObject(body + (name to it)) } }
        is JsonArray -> listOf(JsonPrimitive("wrong"), JsonObject(mapOf("wrong" to body))) +
            body.indices.flatMap { at -> wrongTypes(body[at]).map { wrong -> JsonArray(body.mapIndexed { index, value -> if (index == at) wrong else value }) } }
        is JsonPrimitive -> listOf(JsonArray(listOf(body)), JsonObject(mapOf("wrong" to body)), if (body.isString) JsonPrimitive(5) else JsonPrimitive("wrong"))
    }
}
