package app.otto.garage

import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.Cab
import app.otto.model.CarDetails
import app.otto.model.DecodeWarning
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.EngineForm
import app.otto.model.Fuel
import app.otto.model.Gearbox
import app.otto.model.Induction
import app.otto.model.Plant
import app.otto.model.Transmission
import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertEquals

class VpicAnswerTest {
    private fun decode(body: String) = vpicAnswer(200, body)

    @Test
    fun aCleanDecodeGivesEveryDetail() {
        val build = Build(
            trim = "EX-V6",
            body = BodyStyle.Coupe,
            transmission = Transmission(Gearbox.Automatic, 5),
            plant = Plant("Marysville", "Ohio", "United States"),
            horsepower = 240,
            engineForm = EngineForm.V,
        )
        val details = CarDetails("Honda", "Accord", 2003, Engine.Combustion(3.0, 6, code = "J30A4"), Fuel.Gasoline, build)
        assertEquals(VinDecode.Decoded(details, warnings = emptySet()), decode(vpicAccord))
    }

    @Test
    fun aBatteryCarHasAnElectricMotorAndAWrongCheckDigitIsKept() {
        val build = Build(body = BodyStyle.Sedan, transmission = Transmission(Gearbox.Automatic, 1), plant = Plant("Fremont", "California", "United States"))
        assertEquals(VinDecode.Decoded(CarDetails("Tesla", "Model 3", 2019, Engine.ElectricMotor, Fuel.Electric, build), warnings = setOf(DecodeWarning.CheckDigitWrong)), decode(vpicModel3))
    }

    @Test
    fun aHybridKeepsItsCombustionEngineAndADriveThatNamesNoAxleIsLeftUnknown() {
        val details = CarDetails("Toyota", "Prius", 2010, Engine.Combustion(1.8, 4, code = "2ZR-FXE+3JM"), Fuel.Hybrid, Build(series = "ZVW30L", body = BodyStyle.Hatchback, plant = Plant("Toyota City", "Aichi", "Japan")))
        assertEquals(VinDecode.Decoded(details, warnings = setOf(DecodeWarning.CheckDigitWrong)), decode(vpicPrius))
    }

    @Test
    fun aPartialDecodeLeavesTheBlanksUnknown() {
        val honda = """{"Results":[{"Make":"HONDA","Model":"","ModelYear":"2007","PlantCountry":"JAPAN","ErrorCode":"1,14"}]}"""
        assertEquals(VinDecode.Decoded(CarDetails("Honda", null, 2007, null, null, Build(plant = Plant(country = "Japan"))), warnings = setOf(DecodeWarning.CheckDigitWrong)), decode(honda))
    }

    @Test
    fun aVinThatNhtsaCannotReadKeepsOnlyItsMakeSoAnXc60IsNotSavedAsA1985Volvo760() {
        val xc60 = """{"Results":[{"Make":"VOLVO","Model":"760 Series","ModelYear":"1985","BodyClass":"Wagon","ErrorCode":"1,5,14"}]}"""
        val peugeot208 = """{"Results":[{"Make":"PEUGEOT","Model":"505","ModelYear":"1987","ErrorCode":"5,14"}]}"""
        assertEquals(VinDecode.Decoded(CarDetails("Volvo", null, null, null, null), warnings = setOf(DecodeWarning.CheckDigitWrong)), decode(xc60))
        assertEquals(VinDecode.Decoded(CarDetails("Peugeot", null, null, null, null), warnings = emptySet()), decode(peugeot208))
        assertEquals(VinDecode.Decoded(CarDetails("Volkswagen", null, null, null, null), warnings = setOf(DecodeWarning.CheckDigitWrong)), decode(vpicGolf))
    }

    @Test
    fun aVinThatNhtsaHasNoDataForKeepsOnlyItsMakeSoA2013AudiIsNotSavedAsA1984() {
        val q3 = """{"Results":[{"Make":"AUDI","Model":"","ModelYear":"1984","ErrorCode":"8"}]}"""
        assertEquals(VinDecode.Decoded(CarDetails("Audi", null, null, null, null), warnings = emptySet()), decode(q3))
    }

    @Test
    fun aGuessedYearWithNoMakeIsAnUnknownVin() {
        assertEquals(VinDecode.UnknownVin, decode("""{"Results":[{"Make":"","Model":"","ModelYear":"1989","ErrorCode":"1,5,14,400"}]}"""))
    }

    private fun buildOf(vararg fields: Pair<String, String>): Build {
        val named = (listOf("Make" to "FORD", "Model" to "F-150") + fields).joinToString(",") { (name, value) -> "\"$name\":\"$value\"" }
        return (decode("""{"Results":[{$named}]}""") as VinDecode.Decoded).details.build
    }

    @Test
    fun aTruckKeepsItsPlantItsPowerItsCabAndTheFormOfItsEngine() {
        val build = buildOf(
            "PlantCity" to "DEARBORN",
            "PlantState" to "MICHIGAN",
            "PlantCountry" to "UNITED STATES (USA)",
            "EngineHP" to "365",
            "EngineHP_to" to "",
            "BodyCabType" to "Crew/Super Crew/Crew Max",
            "EngineConfiguration" to "V-Shaped",
        )
        assertEquals(Build(plant = Plant("Dearborn", "Michigan", "United States"), horsepower = 365, cab = Cab.Crew, engineForm = EngineForm.V), build)
    }

    @Test
    fun theWordsAroundAPlantsNameAreLeftOutAndTheRestIsSpelledAsAName() {
        fun plant(city: String, state: String, country: String) = buildOf("PlantCity" to city, "PlantState" to state, "PlantCountry" to country).plant
        assertEquals(Plant("Born", country = "Netherlands"), plant("BORN", "", "NETHERLANDS"))
        assertEquals(Plant("St. Paul", "Minnesota", "United States"), plant("ST. PAUL", "MINNESOTA", "UNITED STATES (USA)"))
        assertEquals(Plant("Stuttgart-Zuffenhausen", country = "Germany"), plant("STUTTGART-ZUFFENHAUSEN", "", "GERMANY"))
        assertEquals(Plant("Toluca", "State of Mexico", "Mexico"), plant("TOLUCA", "STATE OF MEXICO", "MEXICO"))
        assertEquals(Plant("Gent", country = "Belgium"), plant("GENT PLANT", "", "BELGIUM"))
        assertEquals(Plant("Kyushu", "Fukuoka", "Japan"), plant("KYUSHU PLANT, MIYAKO-GUN", "FUKUOKA", "JAPAN"))
        assertEquals(Plant(state = "Baja California", country = "Mexico"), plant("", "BAJA CALIFORNIA", "MEXICO"))
    }

    @Test
    fun nissansTennesseePlantIsSpelledRightWhereNhtsaMisspellsIt() {
        assertEquals("Smyrna, Tennessee", buildOf("PlantCity" to "SMYMA", "PlantState" to "TENNESSEE", "PlantCountry" to "UNITED STATES (USA)").plant?.place)
    }

    @Test
    fun aRangeOfPowersIsLeftUnknownAndAFractionIsRounded() {
        assertEquals(null, buildOf("EngineHP" to "132", "EngineHP_to" to "148").horsepower)
        assertEquals(192, buildOf("EngineHP" to "191.6").horsepower)
    }

    @Test
    fun aHybridsPowerIsLeftUnknownBecauseItLeavesOutTheElectricMotor() {
        assertEquals(null, buildOf("EngineHP" to "162", "ElectrificationLevel" to "HEV (Hybrid Electric Vehicle) - Level Unknown").horsepower)
    }

    @Test
    fun theSuvAndCrossoverNamesNhtsaUsesNowAreRead() {
        assertEquals(BodyStyle.Suv, buildOf("BodyClass" to "Sport Utility Vehicle [SUV]/Multipurpose Vehicle [MPV]").body)
        assertEquals(BodyStyle.Crossover, buildOf("BodyClass" to "Crossover Utility Vehicle [CUV]").body)
    }

    @Test
    fun aTwoWheelDriveThatNamesNoAxleIsLeftUnknown() {
        assertEquals(null, buildOf("DriveType" to "4x2").drive)
    }

    @Test
    fun aTurboEngineWithAManualGearboxAndAllWheelDriveIsKept() {
        val body =
            """{"Results":[{"Make":"SUBARU","Model":"WRX","ModelYear":"2015","DisplacementL":"2.0","EngineCylinders":"4","EngineModel":"FA20DIT",""" +
                """"Turbo":"Yes","DriveType":"AWD/All-Wheel Drive","TransmissionStyle":"Manual/Standard","TransmissionSpeeds":"6",""" +
                """"Trim":"Premium","BodyClass":"Sedan/Saloon"}]}"""
        val details = (decode(body) as VinDecode.Decoded).details
        assertEquals(Engine.Combustion(2.0, 4, code = "FA20DIT", induction = Induction.Turbocharged), details.engine)
        assertEquals(Build(trim = "Premium", body = BodyStyle.Sedan, drive = Drive.AllWheel, transmission = Transmission(Gearbox.Manual, 6)), details.build)
    }

    @Test
    fun aSuperchargerNamedInTheEngineNotesIsKept() {
        val body =
            """{"Results":[{"Make":"JAGUAR","Model":"F-Type","ModelYear":"2016","DisplacementL":"3.0","EngineCylinders":"6",""" +
                """"Turbo":"No","OtherEngineInfo":"Supercharged","DriveType":"RWD/Rear-Wheel Drive"}]}"""
        val details = (decode(body) as VinDecode.Decoded).details
        assertEquals(Engine.Combustion(3.0, 6, induction = Induction.Supercharged), details.engine)
        assertEquals(Build(drive = Drive.RearWheel), details.build)
    }

    @Test
    fun blankNotApplicableAndUnfamiliarBuildValuesAreLeftUnknown() {
        val body =
            """{"Results":[{"Make":"FORD","Model":"Focus","ModelYear":"2012","DisplacementL":"2.0","EngineModel":"Not Applicable","Turbo":"No",""" +
                """"Trim":"  ","Series":"Not Applicable","BodyClass":"Hovercraft","DriveType":"6x6","TransmissionStyle":"Sequential","TransmissionSpeeds":"6"}]}"""
        val details = (decode(body) as VinDecode.Decoded).details
        assertEquals(Engine.Combustion(2.0, null), details.engine)
        assertEquals(Build.None, details.build)
    }

    @Test
    fun errorCodeElevenWarnsThatTheModelYearMayBeWrong() {
        assertEquals(setOf(DecodeWarning.ModelYearWrong), (decode("""{"Results":[{"Make":"FORD","Model":"Focus","ModelYear":"2012","ErrorCode":"11"}]}""") as VinDecode.Decoded).warnings)
    }

    @Test
    fun aWrongCheckDigitAndAWrongModelYearAreBothKept() {
        assertEquals(setOf(DecodeWarning.CheckDigitWrong, DecodeWarning.ModelYearWrong), (decode("""{"Results":[{"Make":"FORD","Model":"Focus","ModelYear":"2012","ErrorCode":"1, 11"}]}""") as VinDecode.Decoded).warnings)
    }

    @Test
    fun theMakeIsSpelledAsTheBrandWritesItAndTheModelIsKeptAsGiven() {
        val spelled = listOf("FORD" to "F-150", "BMW" to "M3", "GMC" to "Sierra 1500", "TOYOTA" to "RAV4", "MERCEDES-BENZ" to "C-Class", "LAND ROVER" to "Range Rover", "MCLAREN" to "720S", "MINI" to "Cooper")
            .map { (make, model) ->
                (decode("""{"Results":[{"Make":"$make","Model":"$model","ModelYear":"2020"}]}""") as VinDecode.Decoded).details.let { "${it.make} ${it.model}" }
            }
        assertEquals(
            listOf("Ford F-150", "BMW M3", "GMC Sierra 1500", "Toyota RAV4", "Mercedes-Benz C-Class", "Land Rover Range Rover", "McLaren 720S", "MINI Cooper"),
            spelled,
        )
    }

    @Test
    fun aMakeThatIsNotAllCapsIsKeptAsGiven() {
        assertEquals("smart", (decode("""{"Results":[{"Make":"smart","Model":"fortwo","ModelYear":"2015"}]}""") as VinDecode.Decoded).details.make)
    }

    @Test
    fun aVinWithNoMakeModelOrYearIsUnknown() {
        assertEquals(VinDecode.UnknownVin, decode(vpicUnknown))
    }

    @Test
    fun aFuelTheAppDoesNotKnowIsLeftUnknownNotGuessed() {
        assertEquals(VinDecode.Decoded(CarDetails("Ford", "Model T", 1981, null, null), warnings = emptySet()), decode("""{"Results":[{"Make":"FORD","Model":"Model T","ModelYear":"1981","FuelTypePrimary":"Neat Ethanol (E100)"}]}"""))
    }

    @Test
    fun anErrorStatusOrAnUnreadableBodyIsABadAnswer() {
        val answers = listOf(vpicAnswer(503, vpicAccord), decode("<html>"), decode("""{"Results":[]}"""))
        assertEquals(List(3) { VinDecode.Failed(LookupProblem.BadAnswer) }, answers)
    }

    @Test
    fun theLookupAsksForJsonForOneVin() {
        assertEquals(
            "https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVinValues/1HGCM82633A004352?format=json",
            vpicDecodeUrl(Vin.parse("1HGCM82633A004352")!!),
        )
    }
}
