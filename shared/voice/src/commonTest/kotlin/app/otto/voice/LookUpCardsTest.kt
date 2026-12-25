package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class LookUpCardsTest {
    private val sensor = GuideFacts(
        id = "gti-catalyst",
        title = "Catalytic converter",
        signs = "Code P0420 with no other code.",
        difficulty = GuideDifficulty.Hard,
        time = "3 hours",
        tools = listOf("Socket set"),
        parts = listOf("Converter", "Gaskets"),
        steps = listOf("Let the exhaust cool.", "Undo the bolts."),
        cautions = listOf("The exhaust burns."),
        source = "https://example.com/gti-catalyst",
    )
    private val coils = sensor.copy(id = "gti-coils", title = "Ignition coils", signs = "Code P0301.")

    @Test
    fun theGuideCardListsWhatTheJobTakesThenItsSteps() {
        val lines = listOf(
            CardLine.Fact("Difficulty", "Hard"),
            CardLine.Fact("Time", "3 hours"),
            CardLine.Point("Parts", "Converter\nGaskets"),
            CardLine.Point("Tools", "Socket set"),
            CardLine.Point("Cautions", "The exhaust burns."),
            CardLine.Step(1, "Let the exhaust cool."),
            CardLine.Step(2, "Undo the bolts."),
        )
        assertEquals(CallCard.Facts(FactTopic.RepairGuide, "Catalytic converter", lines), LookUpCards.guide(sensor))
    }

    @Test
    fun aListOfGuidesShowsTheOneForTheStoredCode() {
        assertEquals(listOf(LookUpCards.guide(sensor)), LookUpCards.guideForStoredCode(gtiWithACatalystCode, listOf(coils, sensor)))
        assertEquals(emptyList(), LookUpCards.guideForStoredCode(gtiWithACatalystCode, listOf(coils)))
    }

    @Test
    fun aCarNotInThePortTableShowsNoPortCard() {
        val gti = checkNotNull(VehicleKey.of(gtiWithACatalystCode.details))
        assertEquals(emptyList(), LookUpCards.port(gti, PortLocation.NotInTable))
        assertEquals(listOf<CallCard>(CallCard.Facts(FactTopic.ObdPort, gti.spoken, listOf(CardLine.Point("Under the dashboard")))), LookUpCards.port(gti, PortLocation.Found("under the dashboard")))
    }
}
