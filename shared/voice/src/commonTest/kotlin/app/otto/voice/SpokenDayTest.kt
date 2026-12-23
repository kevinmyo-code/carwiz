package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class SpokenDayTest {
    private val today = LocalDate(2026, 12, 13)

    @Test
    fun aDayIsSpokenAsAnOrdinal() {
        val spoken = listOf(1, 2, 3, 4, 11, 12, 13, 20, 21, 22, 23, 30, 31).map { SpokenDay.of(LocalDate(2026, 10, it), today).removePrefix("October ") }
        assertEquals(listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "20th", "21st", "22nd", "23rd", "30th", "31st"), spoken)
    }

    @Test
    fun aYearIsSaidOnlyWhenItIsNotThisOne() {
        assertEquals("December 3rd", SpokenDay.of(LocalDate(2026, 12, 3), today))
        assertEquals("December 3rd, 2025", SpokenDay.of(LocalDate(2025, 12, 3), today))
    }
}
