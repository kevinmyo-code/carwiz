package app.otto.garage.playbook

import app.otto.garage.guide.checkedRepairGuides
import app.otto.garage.leak.checkedFluidLeaks
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ChassisCodesTest {
    private val turbo = Induction.Turbocharged

    private data class Advice(val guides: List<String>, val leaks: List<String>, val variants: List<String>, val family: String?, val leakMap: String)

    private val nothing = adviceFor(car("BMW", "no such model", 2003, 3.0))

    private fun car(make: String, model: String, year: Int, liters: Double?, induction: Induction? = null) =
        CarDetails(make, model, year, liters?.let { Engine.Combustion(it, null, induction = induction) }, Fuel.Gasoline)

    private fun adviceFor(car: CarDetails) = Advice(
        guides = checkedRepairGuides.forCar(car).map { it.id },
        leaks = checkedFluidLeaks.forCar(car).map { it.part },
        variants = Playbooks.variants.filter { variant -> variant.cars.any { it.fits(car) } }.map { it.finding },
        family = EngineFamilies.of(car)?.name,
        leakMap = VacuumLeakMaps.of(car).engine,
    )

    private fun CarDetails.getsTheSameAs(vararg coded: String) = coded.forEach { name ->
        assertNotEquals(nothing, adviceFor(this), "$year $model has nothing to compare")
        assertEquals(adviceFor(this), adviceFor(copy(model = name)), "$year $name")
    }

    private fun CarDetails.getsNothing() = assertEquals(nothing, adviceFor(this), "$year $model")

    @Test
    fun aBmwNamedWithItsChassisCodeGetsWhatThePlainNameGets() {
        car("BMW", "325i", 1994, 2.5).getsTheSameAs("E36 325i", "325i E36", "325i (E36)")
        car("BMW", "328i", 1997, 2.8).getsTheSameAs("E36 328i")
        car("BMW", "318ti", 1999, 1.9).getsTheSameAs("e36 318ti")
        car("BMW", "M3", 1997, 3.2).getsTheSameAs("E36 M3", "M3 E36")
        car("BMW", "328i", 1999, 2.8).getsTheSameAs("E46 328i")
        car("BMW", "330i", 2003, 3.0).getsTheSameAs("E46 330i")
        car("BMW", "330Ci", 2006, 3.0).getsTheSameAs("E46 330Ci")
        car("BMW", "3 Series", 2003, 2.5).getsTheSameAs("E46 3 Series", "3 Series E46")
        car("BMW", "M3", 2004, 3.2).getsTheSameAs("E46 M3")
        car("BMW", "330i", 2006, 3.0).getsTheSameAs("E90 330i")
        car("BMW", "328i", 2009, 3.0).getsTheSameAs("E92 328i")
    }

    @Test
    fun aB48OrB58NamedWithItsChassisCodeGetsWhatThePlainNameGets() {
        car("BMW", "340i", 2017, 3.0, turbo).getsTheSameAs("F30 340i")
        car("BMW", "330i", 2018, 2.0, turbo).getsTheSameAs("F30 330i")
        car("BMW", "330i xDrive", 2019, 2.0, turbo).getsTheSameAs("G20 330i xDrive", "330i xDrive G20")
        car("BMW", "M340i", 2021, 3.0, turbo).getsTheSameAs("G20 M340i")
        car("BMW", "440i", 2018, 3.0, turbo).getsTheSameAs("F32 440i")
        car("BMW", "M440i", 2022, 3.0, turbo).getsTheSameAs("G22 M440i")
        car("BMW", "M240i", 2018, 3.0, turbo).getsTheSameAs("F22 M240i")
        car("BMW", "540i", 2019, 3.0, turbo).getsTheSameAs("G30 540i")
        car("BMW", "X3", 2020, 2.0, turbo).getsTheSameAs("X3 G01")
        car("BMW", "X1", 2018, 2.0, turbo).getsTheSameAs("X1 F48")
        car("Toyota", "Supra", 2021, 3.0, turbo).getsTheSameAs("Supra A90")
    }

    @Test
    fun aMitsubishiNamedWithItsChassisCodeGetsWhatThePlainNameGets() {
        car("Mitsubishi", "Lancer", 1998, 1.8).getsTheSameAs("Lancer CK", "CK Lancer", "Lancer CK4A", "Lancer CM5A")
        car("Mitsubishi", "Lancer Evolution", 2012, 2.0, turbo).getsTheSameAs("Evo X", "Evo X CZ4A", "Lancer CZ4A", "CZ4A")
        car("Mitsubishi", "Lancer Evolution", 2006, 2.0, turbo).getsTheSameAs("Evo 9 CT9A")
        car("Mitsubishi", "Outlander", 2020, 2.4).getsTheSameAs("Outlander GF")
    }

    @Test
    fun aHondaNamedWithItsChassisCodeGetsWhatThePlainNameGets() {
        car("Honda", "Civic", 1994, 1.6).getsTheSameAs("Civic EG6", "EG6 Civic", "Civic SiR EG6", "Civic EG", "EG6")
        car("Honda", "del Sol", 1995, 1.6).getsTheSameAs("del Sol EG2")
        car("Honda", "Civic", 1998, 1.6).getsTheSameAs("Civic EK", "EK Civic", "Civic EK4")
        car("Honda", "Civic Si", 1999, 1.6).getsTheSameAs("Civic Si EM1")
        car("Honda", "Civic Type R", 1999, 1.6).getsTheSameAs("Civic Type R EK9", "Civic EK9", "EK9")
        car("Honda", "Civic Type R", 2008, 2.0).getsTheSameAs("Civic Type R FD2", "FD2 Civic Type R")
        car("Honda", "Civic Si", 2004, 2.0).getsTheSameAs("Civic Si EP3")
        car("Honda", "Civic Si", 2007, 2.0).getsTheSameAs("Civic Si FG2")
        car("Honda", "Civic Type R", 2019, 2.0, turbo).getsTheSameAs("Civic Type R FK8", "Civic FK8")
        car("Honda", "S2000", 2003, 2.0).getsTheSameAs("S2000 AP1")
        car("Acura", "Integra", 1997, 1.8).getsTheSameAs("Integra DC2")
        car("Acura", "RSX", 2004, 2.0).getsTheSameAs("RSX DC5")
        car("Acura", "TSX", 2006, 2.4).getsTheSameAs("TSX CL9")
    }

    @Test
    fun aSuzukiMazdaOrNissanNamedWithItsChassisCodeGetsWhatThePlainNameGets() {
        car("Suzuki", "Swift Sport", 2008, 1.6).getsTheSameAs("Swift Sport ZC31S", "Swift ZC31S")
        car("Suzuki", "Swift Sport", 2014, 1.6).getsTheSameAs("Swift Sport ZC32S", "Swift ZC32S")
        car("Suzuki", "Swift Sport", 2019, 1.4, turbo).getsTheSameAs("Swift Sport ZC33S", "Swift ZC33S")
        car("Mazda", "Miata", 1992, 1.6).getsTheSameAs("Miata NA", "NA Miata", "MX-5 NA", "MX-5 Miata NA6")
        car("Mazda", "MX-5 Miata", 2003, 1.8).getsTheSameAs("Miata NB")
        car("Mazda", "MX-5", 2008, 2.0).getsTheSameAs("MX-5 NC")
        car("Mazda", "MX-5 Miata", 2019, 2.0).getsTheSameAs("MX-5 Miata ND")
        car("Nissan", "240SX", 1993, 2.4).getsTheSameAs("240SX S13", "240SX (S13)")
        car("Nissan", "180SX", 1996, 2.0, turbo).getsTheSameAs("180SX RPS13")
        car("Nissan", "240SX", 1996, 2.4).getsTheSameAs("240SX S14")
    }

    @Test
    fun aJeepNamedWithItsChassisCodeGetsWhatThePlainNameGets() {
        car("Jeep", "Cherokee", 1993, 4.0).getsTheSameAs("Cherokee XJ")
        car("Jeep", "Cherokee", 1998, 2.5).getsTheSameAs("Cherokee XJ")
        car("Jeep", "Cherokee", 1998, 4.0).getsTheSameAs("Cherokee XJ", "XJ Cherokee", "XJ")
        car("Jeep", "Grand Cherokee", 2002, 4.0).getsTheSameAs("Grand Cherokee WJ")
        car("Jeep", "Wrangler", 2014, 3.6).getsTheSameAs("Wrangler JK")
    }

    @Test
    fun aFordF150GetsTheSameWithAndWithoutItsDash() {
        listOf(2013, 2016, 2019).forEach { car("Ford", "F-150", it, 3.5, turbo).getsTheSameAs("F150", "F 150") }
    }

    @Test
    fun aCodeFromAnotherGenerationThanTheYearGetsNothing() {
        car("Jeep", "Cherokee XJ", 2016, 2.4).getsNothing()
        car("Honda", "Civic EK", 1994, 1.6).getsNothing()
        car("Honda", "Civic EG6", 1998, 1.6).getsNothing()
        car("BMW", "E36 M3", 2004, 3.2).getsNothing()
        car("BMW", "E36 328i", 1999, 2.8).getsNothing()
        car("BMW", "E46 330i", 2006, 3.0).getsNothing()
        car("BMW", "E90 325i", 2005, 2.5).getsNothing()
        car("BMW", "F30 330i", 2019, 2.0, turbo).getsNothing()
        car("Mazda", "Miata NA", 2001, 1.8).getsNothing()
        car("Mitsubishi", "Lancer CK", 2004, 2.0).getsNothing()
        car("Nissan", "240SX S13", 1996, 2.4).getsNothing()
        car("Suzuki", "Swift Sport ZC31S", 2014, 1.6).getsNothing()
    }

    @Test
    fun aCodeThatDoesNotBelongToTheModelIsNotDropped() {
        car("Jeep", "Grand Cherokee XJ", 1999, 4.0).getsNothing()
        car("Honda", "Accord EG6", 1994, 2.2).getsNothing()
        car("Honda", "Civic XJ", 1998, 1.6).getsNothing()
        car("BMW", "X3 G05", 2020, 2.0, turbo).getsNothing()
    }

    @Test
    fun anEngineSizeStillDecidesWithAChassisCode() {
        val unknown = adviceFor(car("Jeep", "Cherokee XJ", 1998, null))
        assertEquals(adviceFor(car("Jeep", "Cherokee", 1998, null)), unknown)
        assertNotEquals(adviceFor(car("Jeep", "Cherokee XJ", 1998, 4.0)), unknown)
        assertNotEquals(adviceFor(car("Jeep", "Cherokee XJ", 1998, 4.0)), adviceFor(car("Jeep", "Cherokee XJ", 1998, 2.5)))
    }

    @Test
    fun aBareCodeThatSeveralModelsShareGetsNothing() {
        car("BMW", "E46", 2003, 3.0).getsNothing()
        car("Mazda", "N/A", 1995, 1.8).getsNothing()
        car("Honda", "FD2", 2008, 2.0).getsNothing()
    }
}
