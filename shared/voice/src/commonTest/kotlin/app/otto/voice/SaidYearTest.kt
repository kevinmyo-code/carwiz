package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SaidYearTest {
    @Test
    fun hearsTheWaysAYearIsSaid() {
        val heard = mapOf(
            2003 to listOf("a 2003 M3", "it's an '03", "an 03 M3", "two thousand three", "two thousand and three", "twenty oh three", "an oh three"),
            1998 to listOf("nineteen ninety eight", "a '98 Civic", "1998.", "a ninety-eight Civic", "ninety eight"),
            2016 to listOf("twenty sixteen", "two thousand sixteen"),
            2000 to listOf("a two thousand Miata", "the year 2000"),
        )
        heard.forEach { (year, lines) -> lines.forEach { assertTrue(SaidYear.heardIn(year, it), "$year in \"$it\"") } }
    }

    @Test
    fun aRoundTensOrATeenAloneIsNotAYear() {
        assertFalse(SaidYear.heardIn(1990, "ninety thousand miles"))
        assertFalse(SaidYear.heardIn(2015, "fifteen minutes ago"))
    }

    @Test
    fun aChassisCodeOrModelNumberIsNotAYear() {
        listOf("It's an E46 M3", "my friend's B58", "a 330i", "the S2000", "three hundred thousand miles").forEach {
            assertFalse(SaidYear.heardIn(2003, it), it)
        }
    }

    @Test
    fun onlyTheCarNamingToolsLoseAnUnsaidYear() {
        val playbook = ModelEvent.ToolCall("code_playbook", mapOf("year" to "2003"))
        assertEquals(YearChecked(playbook, null), SaidYear.checked(playbook, emptyList(), CarSnapshot.NoCar))
    }

    @Test
    fun theYearAlreadySavedOnTheCarStays() {
        val save = ModelEvent.ToolCall("save_car_details", mapOf("year" to "2019", "engine_liters" to "2.0"))
        assertEquals(YearChecked(save, null), SaidYear.checked(save, listOf("it has the 2 liter"), gtiWithACatalystCode))
    }
}
