package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class SavedCarNameTest {
    private val id = CarId("a")
    private val now = at(1_700_000_000)
    private val civic = CarDetails("Honda", "Civic", null, null, null)
    private val year = CarDetails(null, null, 2016, null, null)

    private suspend fun nameOnceTheYearIsKnown(car: String): String {
        val phone = SyncedPhone(MemoryFile("""{"cars":[{"id":"a",$car}],"selected":"a","introduced":true,"sync":{"account":"user-1","head":7}}"""))
        assertEquals(7, phone.marks()?.head, "an old file loads with no loss")
        phone.saved.update { it.hear(year, null, emptySet(), now, CarId("fresh")) }
        return phone.reopened().garage().car(id)!!.name
    }

    private suspend fun restarted(garage: Garage): Garage = SyncedPhone().holds(garage).reopened().garage()

    private fun Garage.hearsTheYear(): String = hear(year, null, emptySet(), now, CarId("fresh")).car(id)!!.name

    @Test
    fun aNameInAnOldFileIsOttosWhenItIsTheOneHeWouldMake() = runTest {
        val told = """"told":{"make":"Honda","model":"Civic"}"""
        assertEquals("2016 Honda Civic", nameOnceTheYearIsKnown(""""name":"Honda Civic",$told"""))
        assertEquals("2016 Honda Civic", nameOnceTheYearIsKnown(""""name":"New car",$told"""))
        assertEquals("Track car", nameOnceTheYearIsKnown(""""name":"Track car",$told"""))
        assertEquals("Honda Civic", nameOnceTheYearIsKnown(""""name":"Honda Civic""""))
    }

    @Test
    fun aNameInAnOldFileCanComeFromTheVinDecode() = runTest {
        val decode = """"vin":"${civicVin.value}","decode":{"outcome":"Decoded","make":"HONDA","model":"Civic"}"""
        assertEquals("2016 HONDA Civic", nameOnceTheYearIsKnown(""""name":"HONDA Civic",$decode"""))
        assertEquals("Mum's", nameOnceTheYearIsKnown(""""name":"Mum's",$decode"""))
    }

    @Test
    fun aTypedNameThatOttoWouldMakeTooStaysWhenTheDetailsChange() = runTest {
        val named = Garage().add(id, "First").tell(id, civic).rename(id, "Honda Civic")
        assertEquals("Honda Civic", named.hearsTheYear())
        assertEquals("Honda Civic", restarted(named).hearsTheYear())
    }

    @Test
    fun aNameTypedInTheFormStaysAndAnEmptyOneIsOttosAcrossARestart() = runTest {
        fun form(name: String) = CarForm(name, vin = "", make = "Honda", model = "Civic", year = "", engine = "", fuel = null, odometer = "")
        val typed = Garage().addByHand(id, form("Honda Civic"), Units.UsCustomary, now)
        val empty = Garage().addByHand(id, form(""), Units.UsCustomary, now)
        assertEquals("Honda Civic", restarted(typed).hearsTheYear())
        assertEquals("2016 Honda Civic", restarted(empty).hearsTheYear())
    }

    @Test
    fun aNameTypedForAScannedCarStays() = runTest {
        val scanned = Garage().addScanned(id, "Honda Civic", null, fullScan).tell(id, civic)
        assertEquals("Honda Civic", scanned.hearsTheYear())
    }

    @Test
    fun aCarTheUserNamesNewCarIsNamedByOttoAgain() = runTest {
        val named = Garage().add(id, "First").tell(id, civic).rename(id, "New car")
        assertEquals("2016 Honda Civic", named.hearsTheYear())
        assertEquals("2016 Honda Civic", restarted(named).hearsTheYear())
    }

    @Test
    fun anAnswerThatTeachesNothingLeavesAFullerNameThatOttoMadeOnAnotherPhone() = runTest {
        val phone = SyncedPhone().holds(Garage().add(id, "New car", corollaVin).tell(id, CarDetails("Toyota", null, null, null, null)))
        phone.take(parts(carKey("a", "name") to """{"name":"2018 Toyota Corolla","byOtto":true}"""))
        phone.saved.update { it.decoded(id, corollaVin, VinDecode.Failed(LookupProblem.Unreachable)) }
        phone.saved.update { it.hear(CarDetails.None, Miles(9), emptySet(), now, CarId("fresh")) }
        assertEquals("2018 Toyota Corolla", phone.garage().car(id)?.name)
    }
}
