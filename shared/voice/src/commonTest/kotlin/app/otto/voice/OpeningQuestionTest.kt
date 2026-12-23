package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.RepairKind
import app.otto.model.UserName
import kotlin.test.Test
import kotlin.test.assertEquals

class OpeningQuestionTest {
    @Test
    fun aNewUserIsAskedTheirNameBeforeTheFirstCar() {
        assertEquals(Opening.OttoAsks("Let's set up your car. First, what should I call you?"), OpeningQuestion.opening(CarSnapshot.NoCar, UserName.NotAsked))
    }

    @Test
    fun aCarMissingADetailAsksTheNameBeforeTheDetailWhenTheNameIsNotAskedYet() {
        assertEquals(Opening.OttoAsks("Before we start, what should I call you?"), OpeningQuestion.opening(gtiNotSetUp, UserName.NotAsked))
    }

    @Test
    fun aKnownDeclinedOrUnreadableNameLeavesTheCarQuestionFirst() {
        listOf(UserName.Known("Sam"), UserName.Declined, null).forEach { name ->
            assertEquals(Opening.OttoAsks("Let's set up your car. What do you drive?"), OpeningQuestion.opening(CarSnapshot.NoCar, name))
            assertEquals(OpeningQuestion.opening(gtiNotSetUp, UserName.Declined), OpeningQuestion.opening(gtiNotSetUp, name))
        }
    }

    @Test
    fun aSetUpCarIsAskedTheNameUntilItIsAnsweredThenTheUserLeads() {
        assertEquals(Opening.OttoAsks("Before we start, what should I call you?"), OpeningQuestion.opening(gtiWithACatalystCode, UserName.NotAsked))
        assertEquals(Opening.UserLeads(gtiWithACatalystCode.name, "Sam"), OpeningQuestion.opening(gtiWithACatalystCode, UserName.Known("Sam")))
    }

    @Test
    fun theUserLeadsWithTheCarCalledByItsSpokenNameNotItsFullName() {
        val f150 = gtiWithACatalystCode.copy(car = "2016 Ford F-150", called = "the F-150")
        assertEquals(Opening.UserLeads("the F-150", "Sam"), OpeningQuestion.opening(f150, UserName.Known("Sam")))
    }

    @Test
    fun aFollowUpComesOnlyWhenOttoHasNothingToAskForSetup() {
        val asked = Recall.Known(emptyList(), mapOf(gtiId to CarRecall(emptyList(), emptyList(), emptyList(), "Is it still shaking?")), emptyList())
        val sam = UserName.Known("Sam")
        assertEquals(Opening.UserLeads(gtiWithACatalystCode.name, "Sam", "Is it still shaking?"), OpeningQuestion.opening(gtiWithACatalystCode, sam, asked))
        assertEquals(Opening.OttoAsks("Before we start, what should I call you?"), OpeningQuestion.opening(gtiWithACatalystCode, UserName.NotAsked, asked))
        assertEquals(OpeningQuestion.opening(gtiNotSetUp, sam), OpeningQuestion.opening(gtiNotSetUp, sam, asked))
        assertEquals(Opening.UserLeads(gtiWithACatalystCode.name, "Sam"), OpeningQuestion.opening(gtiWithACatalystCode, sam, Recall.Unreadable))
    }

    @Test
    fun aRepairToAskAboutComesAheadOfTheMemoryQuestion() {
        val repaired = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(repairToAsk = RepairDone(RepairKind.IgnitionCoil)))
        val asked = Recall.Known(emptyList(), mapOf(gtiId to CarRecall(emptyList(), emptyList(), emptyList(), "Is it still shaking?")), emptyList())
        val sam = UserName.Known("Sam")
        val opening = Opening.UserLeads(repaired.name, "Sam", "Did the ignition coil fix it?")
        assertEquals(opening, OpeningQuestion.opening(repaired, sam, asked))
        assertEquals(opening, OpeningQuestion.opening(repaired, sam, Recall.Known.Nothing))
        assertEquals(listOf(OttoLine.Spoken("Sam, did the ignition coil fix it?", Tone.Advisor)), SpokenGreetings.followUps(opening))
    }

    @Test
    fun aRepairIsNotAskedAboutWhenTheAnswerCouldNotBeSavedOrSetupComesFirst() {
        val setup = gtiWithACatalystCode.setup.copy(repairToAsk = RepairDone(RepairKind.IgnitionCoil))
        val repaired = gtiWithACatalystCode.copy(setup = setup)
        assertEquals(Opening.UserLeads(repaired.name), OpeningQuestion.opening(repaired, null, Recall.Off))
        assertEquals(Opening.UserLeads(repaired.name), OpeningQuestion.opening(repaired, null, Recall.Unreadable))
        assertEquals(Opening.OttoAsks("Before we start, what should I call you?"), OpeningQuestion.opening(repaired, UserName.NotAsked, Recall.Known.Nothing))
    }

    @Test
    fun aGuestCarGetsNoCarFollowUp() {
        val guest = CarSnapshot.Guest(GuestCar(CarDetails("Ford", "F-150", 2016, null, null), GuestReason.Friend))
        assertEquals(Opening.UserLeads(null, "Sam"), OpeningQuestion.opening(guest, UserName.Known("Sam")))
    }

    @Test
    fun aCarTheAdapterHasNotReadAsksForTheAdapterInsteadOfTheEngine() {
        val f150 = CarSnapshot.NotScanned(
            "F-150",
            CarSetup(CarDetails("Ford", "F-150", 2016, null, null), odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer)), readFirst = listOf(CriticalDetail.Engine)),
            id = CarId("F-150"),
        )
        assertEquals(Opening.OttoAsks("Before we start, is your adapter plugged in? I can read the rest from your car."), OpeningQuestion.opening(f150, UserName.Known("Kevin")))
    }
}
