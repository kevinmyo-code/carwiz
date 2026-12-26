package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ReportVinTest {
    @Test
    fun aVinIsHiddenHoweverItIsWritten() {
        listOf(
            "1HGCM82633A004352",
            "1hgcm82633a004352",
            "1HG CM826 33A 004352",
            "1HGCM82633A-004352",
            "1 H G C M 8 2 6 3 3 A 0 0 4 3 5 2",
            "1HGCM826\n33A004352",
            "1HGCM826  33A004352",
        ).forEach { vin -> assertEquals("It read [VIN], which is wrong", ReportVin.masked("It read $vin, which is wrong"), vin) }
    }

    @Test
    fun carTalkWithNoVinIsKeptAsItIs() {
        listOf(
            "U0100 C1201 B1318 P0420 are all stored",
            "my 2007 e90 335i n54 throws a p0420",
            "2014 2015 2016 models all have this issue",
            "call me at 555-123-4567 or 555 987 6543",
            "a 2021 f150 xlt 3.5 ecoboost with a 10R80 transmission",
        ).forEach { said -> assertEquals(said, ReportVin.masked(said)) }
    }
}
