package app.otto.voice

import app.otto.model.RepairKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.TimeZone

class OpenProblemCardTest {
    private val squeal = openIssue("brakes squeal every morning").copy(nextCallAsk = NextCallAsk("did you get those brake pads done?", lastWeek))
    private val recall = Recall.Known(emptyList(), mapOf(gtiId to CarRecall(emptyList(), listOf(openIssue("vibration above 60 mph"), squeal), emptyList())), emptyList())
    private val gti = gtiWithACatalystCode.copy(id = gtiId)

    private fun card(followUp: String?, car: CarSnapshot = gti) = OpenProblemCard.of(Opening.UserLeads("GTI", "Maya", followUp), car, recall, TimeZone.UTC)

    @Test
    fun theProblemOttoAsksAboutIsShownWithItsLastDay() {
        val expected = CallCard.Facts(FactTopic.OpenProblem, "Brakes squeal every morning", listOf(CardLine.Fact("Last talked about", "December 5")))
        assertEquals(expected, card("did you get those brake pads done?"))
    }

    @Test
    fun theRepairOttoAsksAboutIsShown() {
        val repair = RepairDone(RepairKind.IgnitionCoil)
        val repaired = gti.copy(setup = gti.setup.copy(repairToAsk = repair))
        assertEquals(CallCard.Facts(FactTopic.OpenProblem, titled(RepairKind.IgnitionCoil.said)), card(RepairQuestion.about(repair), repaired))
    }

    @Test
    fun anOpeningThatAsksNothingShowsNoCard() {
        assertNull(card(null))
    }
}
