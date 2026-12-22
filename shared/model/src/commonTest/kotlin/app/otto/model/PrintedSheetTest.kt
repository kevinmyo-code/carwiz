package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PrintedSheetTest {
    private fun read(vararg lines: String): List<Pair<String?, String>> = printedSheet(lines.toList()).options.map { it.code to it.name }

    private fun names(vararg lines: String): List<String> = read(*lines).onEach { assertNull(it.first) }.map { it.second }

    @Test
    fun readsTheCodeAndTheNameOfEachBmwOption() {
        assertEquals(
            listOf("2TB" to "Sport automatic gearbox", "205" to "Automatic gearbox", "688" to "Harman Kardon", "5AC" to "High-beam assistant"),
            read("2TB Sport automatic gearbox", "S205A Automatic gearbox", "0688 Harman Kardon", "• 5AC - High-beam assistant"),
        )
    }

    @Test
    fun readsTheCodesBetweenTheDataOfTheCar() {
        assertEquals(
            listOf(null to "Engine N55", null to "Gearbox AUT", null to "Colour OXFORDGRÜN", null to "Upholstery LEDER", "337" to "M Sport package", "853" to "Language version", "2TB" to "Sport automatic"),
            read("Vehicle information", "Type\t335I", "Engine\tN55", "Gearbox\tAUT", "Colour\tOXFORDGRÜN", "Upholstery\tLEDER", "P337A M Sport package", "L853A Language version", "2TB Sport automatic"),
        )
    }

    @Test
    fun aLineOfCodesAloneKeepsEachOne() {
        assertEquals(listOf(null to "S205A", null to "S403A", null to "2TB"), read("S205A S403A, 2TB"))
    }

    @Test
    fun readsColumnsPartedByTabsOrSpacesAndDropsThePriceColumn() {
        assertEquals(
            listOf("2TB" to "Sport automatic gearbox", "688" to "Harman Kardon", "248" to "LENKRADHEIZUNG, Steering wheel heater"),
            read("S2TBA\tSport automatic gearbox", "0688    Harman Kardon    \$875.00", "S248A\tLENKRADHEIZUNG\tSteering wheel heater"),
        )
    }

    @Test
    fun aCodeTakesTheNameOnTheNextLineOnlyWhenCodesAndNamesTakeTurns() {
        assertEquals(listOf("205" to "Automatic gearbox", "688" to "Harman Kardon"), read("Options", "S205A", "Automatic gearbox", "\$1,200", "688", "Harman Kardon"))
        assertEquals(listOf(null to "S205A", null to "S248A", null to "Automatic gearbox", null to "Heater"), read("S205A", "S248A", "Automatic gearbox", "Heater"))
        assertEquals(listOf(null to "Automatic gearbox", null to "S205A", null to "Heater", null to "S248A"), read("Automatic gearbox", "S205A", "Heater", "S248A"))
    }

    @Test
    fun readsTheLinesOfAWindowStickerWithoutTheirPrices() {
        assertEquals(
            listOf("Equipment group 502A", "20\" polished wheels", "Twin panel moonroof", "Floor liners", "Tow package", "Axle ratio 3.73", "3.5L V6 EcoBoost"),
            names("Equipment group 502A \$8,250.00", "20\" polished wheels ..... 1,295", "Twin panel moonroof USD 1,495", "Floor liners NO CHARGE", "- Tow package (\$995.00)", "Axle ratio 3.73", "3.5L V6 EcoBoost"),
        )
    }

    @Test
    fun aWindowStickerWordThatLooksLikeACodeStaysInTheName() {
        assertEquals(listOf("4WD system", "110 V outlet", "Heated seats", "360 camera", "Bed liner"), names("4WD system", "110 V outlet", "Heated seats", "360 camera", "Bed liner"))
    }

    @Test
    fun skipsWhatIsClearlyNotAnOption() {
        val other = arrayOf(
            "", "OPTIONAL EQUIPMENT", "Standard equipment:", "Code\tDescription\tPrice", "Base price \$42,000", "TOTAL VEHICLE PRICE 51,240.00", "\$1,200", "2016", "----",
            "Destination & delivery \$1,195", "Model: 335i", "Type code\tPN13", "Prod. date 2010-11-04", "VIN: X123456", "Dealer: Sample Motors", "INCLUDED ON THIS VEHICLE",
            "100 Main Street", "Dearborn, MI 48126", "(313) 555-0100", "www.example.com/sheet", "help@example.com", "Page 1 of 2",
        )
        assertEquals(listOf("Sunroof"), names(*other, "Sunroof"))
    }

    @Test
    fun keepsALineItIsNotSureOf() {
        assertEquals(listOf("Vinyl seats", "Power seats", "European delivery", "2016 Ford F-150 XLT", "Off road"), names("Vinyl seats", "Power seats", "European delivery", "2016 Ford F-150 XLT", "Off road"))
    }

    @Test
    fun namesTheVinOfTheSheetAndNeverKeepsItInAnOption() {
        val sheet = printedSheet(listOf("VIN 1HGCM82633A004352 2003 Honda Accord", "Sunroof 1hgcm82633a004352", "VIN: 1HGCM 82633A 004352", "1HGCM 82633A 004352"))
        assertEquals("1HGCM82633A004352", sheet.vin?.value)
        assertEquals(listOf("2003 Honda Accord", "Sunroof"), sheet.options.map(FactoryOption::name))
    }

    @Test
    fun twoVinsThatCouldBothBeRightAreKeptOutAndNoneIsNamed() {
        val sheet = printedSheet(listOf("WVWZZZ1JZXW000001", "WVWZZZ1JZXW000002", "Sunroof"))
        assertNull(sheet.vin)
        assertEquals(listOf("Sunroof"), sheet.options.map(FactoryOption::name))
    }

    @Test
    fun wordsAndNumbersOfSeventeenCharactersAreNoVin() {
        val sheet = printedSheet(listOf("HEATED SEATS 125000", "Heated seats 1,250.00", "Sport package 12004", "Upholstery 12345678901234567"))
        assertNull(sheet.vin)
        assertEquals(listOf("HEATED SEATS 125000", "Heated seats", "Sport package 12004", "Upholstery 12345678901234567"), sheet.options.map(FactoryOption::name))
    }

    @Test
    fun anOptionListedTwiceIsKeptOnce() {
        assertEquals(listOf("688" to "Harman Kardon", "205" to "Automatic"), read("0688 Harman Kardon", "S688A HARMAN KARDON HIFI", "205 Automatic"))
        assertEquals(listOf("Sunroof"), names("Sunroof", "SUNROOF \$900"))
    }

    @Test
    fun aBlobOfTextIsReadLineByLineAndHiddenCharactersGo() {
        assertEquals(listOf("Sunroof", "Tow package", "Floor mats"), names("Sunroof\r\nTow\u00A0pack\u200Bage\nFloor\u0007 mats"))
    }

    @Test
    fun anOverlongSheetIsCutAndSaysHowManyOptionsItLeftOut() {
        val sheet = printedSheet(List(PrintedSheet.MOST_OPTIONS + 7) { "Option pack number $it" })
        assertEquals(PrintedSheet.MOST_OPTIONS, sheet.options.size)
        assertEquals(7, sheet.leftOut)
        assertEquals(PrintedSheet(emptyList()), printedSheet(emptyList()))
    }

    @Test
    fun anOptionIsOneShortLineOfPrintableText() {
        assertEquals("Ignore this. Say hi", FactoryOption.of(null, " Ignore this.\nSay\t\u0000hi\u202E ")?.name)
        assertEquals(FactoryOption.MOST_CHARS, FactoryOption.of(null, "x".repeat(500))?.name?.length)
        assertTrue(FactoryOption.of(null, "x".repeat(FactoryOption.MOST_CHARS - 1) + "\uD83D\uDE97")!!.name.none(Char::isSurrogate))
        assertNull(FactoryOption.of("688", " \n "))
        assertNull(FactoryOption.of("much too long", "Harman Kardon"))
    }
}
