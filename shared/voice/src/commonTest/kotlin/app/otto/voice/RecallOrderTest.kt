package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class RecallOrderTest {
    private fun recall(campaign: String, year: Int) = airBagRecall.copy(campaignNumber = campaign, reportedOn = LocalDate(year, 1, 15))

    @Test
    fun recallsThatSayParkItComeFirstNewestFirstThenTheRestNewestFirst() {
        val recalls = listOf(recall("a", 2015), recall("b", 2022), recall("c", 2016).copy(parkOutside = true), recall("d", 2018).copy(parkIt = true))
        assertEquals(listOf("d", "c", "b", "a"), recalls.mostUrgentFirst().map { it.campaignNumber })
    }

    @Test
    fun theMakersPartNamesReadInPlainCase() {
        assertEquals("Air bags, frontal, driver side, inflator module", airBagRecall.part)
        assertEquals(listOf("Engine", "Air bags"), m3Pack.ownerReports.components.map { it.part })
        assertEquals("Back over prevention, sensing system, camera", airBagRecall.copy(component = "BACK OVER PREVENTION: SENSING SYSTEM: CAMERA").part)
    }
}
