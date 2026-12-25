package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Engine
import app.otto.model.DistanceCount
import app.otto.model.DriveSince
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class OttoBriefTest {
    private companion object {
        const val LEAD_WITH_SAFETY =
            "A possible safety problem comes before any setup question: if the user reports a warning light, overheating, low oil " +
                "pressure, brakes, or a check engine light that is flashing or not yet described, deal with that first by the rules " +
                "above, and ask for details only after. When the car facts list details you still need, ask for them before you help " +
                "with anything else, even an open issue."
    }

    private val nothingRemembered = Recall.Known.Nothing
    private val instructions = OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary)).text

    @Test
    fun aScannedCarListsEachCodeWithItsMeaning() {
        assertEquals(
            """
            Car facts for this call:
            - Car: GTI.
            - Details: 2019 VOLKSWAGEN Golf GTI, 2.0 L engine with 4 cylinders, gasoline.
            - The exact engine variant is not known. If you mention a weak point, say you are not sure it applies to this car's engine.
            - Odometer: 41200 miles told by the user on 2026-12-01, 10 days ago.
            - Last scan: 2026-12-11, today.
            - Trouble codes: P0420 (Catalyst efficiency below threshold, bank 1).
            - Smog check: the readiness monitors were not read in the last scan, so you cannot tell whether the car is ready. Never say it is.
            - OBD adapter: OBDLink CX is connected now.
            - Recalls and owner reports: not looked up in this test.
            """.trimIndent(),
            OttoBrief.facts(gtiWithACatalystCode, AdapterSeen.ConnectedNow("OBDLink CX"), issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC),
        )
    }

    @Test
    fun aPendingOnlyCodeIsCalledPendingNeverStored() {
        val pending = gtiWithACatalystCode.copy(codes = listOf(CarCode("P0456", "Evaporative emission system leak detected (very small leak)", pendingOnly = true)))
        val facts = OttoBrief.facts(pending, AdapterSeen.ConnectedNow("OBDLink CX"), issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        val codes = facts.lines().single { it.startsWith("- Trouble codes") }
        assertTrue(codes.startsWith("- Trouble codes: P0456 (Evaporative emission system leak detected (very small leak); pending, not stored:"), codes)
        assertTrue("Call it pending, never stored" in codes, codes)
    }

    @Test
    fun aCleanScanWithTheAdapterConnectedSaysNoCodesAndWhatItCouldNotRead() {
        val facts = OttoBrief.facts(gtiClearAfterARepair.copy(notRead = listOf("readiness monitors")), AdapterSeen.ConnectedNow("OBDLink CX"), issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Trouble codes: none." in facts, facts)
        assertTrue("- Not read in that scan: readiness monitors." in facts, facts)
    }

    @Test
    fun aCleanScanWithNoAdapterConnectedSaysTheLastScanShowedNone() {
        val facts = OttoBrief.facts(gtiClearAfterARepair, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Trouble codes in the last scan: none. No adapter is connected" in facts, facts)
        assertTrue("\"your last scan showed none\"" in facts, facts)
        assertFalse("- Trouble codes: none." in facts, facts)
    }

    @Test
    fun aScanThatReadNoKindOfCodeNeverSaysTheCarHasNone() {
        val unread = gtiClearAfterARepair.copy(codes = null, notRead = listOf("stored codes, pending codes, permanent codes (timed out)"))
        val facts = OttoBrief.facts(unread, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Trouble codes: not read in that scan." in facts, facts)
        assertFalse("Trouble codes: none" in facts, facts)
    }

    @Test
    fun anAdapterPluggedIntoAnotherCarSaysSoAndItsReadingsAreNotThisCarsLiveCodes() {
        val facts = factsWithTheAdapter(AdapterReads.UnknownCar())
        assertTrue("But it is plugged into another car: what it read matches no car in the garage" in facts, facts)
        assertTrue("these codes come from the last scan, not from the car now" in facts, facts)
    }

    @Test
    fun aCarOutsideTheGarageIsNamedByWhatItsVinSays() {
        val facts = factsWithTheAdapter(AdapterReads.UnknownCar("2016 Ford F-150"))
        assertTrue("its VIN says 2016 Ford F-150, which is not in the garage yet. So what it reads is not this car's." in facts, facts)
        assertTrue("ask if they want to switch to it. If they do, call manage_car with name_found and a name for it." in facts, facts)
    }

    @Test
    fun aNewVinThatMayBeThisCarsIsOfferedAsANewCarOrAsThisOne() {
        val facts = factsWithTheAdapter(AdapterReads.UnknownCar("2016 Ford F-150", mayBeThisCar = true))
        assertTrue("the VIN it read is new: no car in the garage has it, and it says 2016 Ford F-150." in facts, facts)
        assertTrue("offer to add it as a new car, or to save it on this car if it is the same one." in facts, facts)
        assertFalse("another car" in facts, facts)
        assertTrue("the VIN it read is new" in factsWithTheAdapter(AdapterReads.UnknownCar(mayBeThisCar = true)))
    }

    @Test
    fun aGarageCarThatGivesNoVinIsTheOneToSwitchToWhenTheCarGivesNone() {
        val facts = factsWithTheAdapter(AdapterReads.UnknownCar(likely = "Moose"))
        assertTrue("it gives no VIN, and neither does the Moose from the garage, so it is probably the Moose." in facts, facts)
        assertTrue("If they do, call manage_car with name_found and car Moose." in facts, facts)
    }

    @Test
    fun aGarageCarThatTheVinDescribesIsTheOneToSwitchTo() {
        val facts = factsWithTheAdapter(AdapterReads.UnknownCar("2016 Ford F-150", likely = "Truck"))
        assertTrue("so it is probably the Truck from the garage." in facts, facts)
        assertTrue("If they do, call manage_car with name_found and car Truck." in facts, facts)
    }

    @Test
    fun anAdapterPluggedIntoAnotherGarageCarNamesItAndSaysHowToMoveTheCallThere() {
        val facts = factsWithTheAdapter(AdapterReads.GarageCar("Accord"))
        assertTrue("But it is plugged into another car from the garage, the Accord, so what it reads is not this car's." in facts, facts)
        assertTrue("If they want to talk about the Accord instead, call connect_adapter" in facts, facts)
        assertTrue("these codes come from the last scan, not from the car now" in facts, facts)
    }

    @Test
    fun aGuestCallIsNotToldToMoveToTheGarageCarTheAdapterIsIn() {
        val facts = factsWithTheAdapter(AdapterReads.GarageCar("Accord"), CarSnapshot.Guest(GuestCar.NoDetails))
        assertTrue("another car from the garage, the Accord" in facts, facts)
        assertFalse("moves this call" in facts, facts)
    }

    @Test
    fun anAdapterLeftInTheGuestCarOrNotReadYetSaysSo() {
        assertTrue("But it is still plugged into the guest car" in factsWithTheAdapter(AdapterReads.GuestCar))
        assertTrue("The app has not read yet which car it is plugged into" in factsWithTheAdapter(AdapterReads.NotReadYet))
    }

    private fun factsWithTheAdapter(reads: AdapterReads, car: CarSnapshot = gtiWithACatalystCode): String =
        OttoBrief.facts(car, AdapterSeen.ConnectedNow("OBDLink CX", reads), issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)

    @Test
    fun aCarWithNoScanNeverSoundsCleanEvenWithTheAdapterConnected() {
        val facts = OttoBrief.facts(gtiNotSetUp, obdLinkConnected, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Car: GTI. It has not been scanned yet, so you do not know its trouble codes. Never say it has no codes or scanned clean." in facts, facts)
        assertFalse("Trouble codes" in facts, facts)
    }

    @Test
    fun withNoCarOttoSetsUpTheFirstCarAndNeedsEveryDetail() {
        val facts = OttoBrief.facts(CarSnapshot.NoCar, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- The user has no car in the app yet. This call sets up their first car." in facts, facts)
        assertTrue("- Details you still need, after any safety problem: make, model, year, engine, fuel, odometer." in facts, facts)
    }

    @Test
    fun theFirstCarIsAskedForWithTheSpecLineNotBeforeWeStart() {
        val facts = OttoBrief.facts(CarSnapshot.NoCar, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("never say \"Before we start\"" in facts, facts)
        assertTrue("ask \"What do you drive?\"" in facts, facts)
    }

    @Test
    fun theFirstCarSetupAsksAgainWhenAnAnswerIsNoMake() {
        val facts = OttoBrief.facts(CarSnapshot.NoCar, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("does not sound like a real make or model" in facts, facts)
    }

    @Test
    fun aGarageCarKeepsTheBeforeWeStartFacts() {
        val facts = OttoBrief.facts(gtiNotSetUp, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("Before we start" !in facts, facts)
        assertTrue("real make or model" !in facts, facts)
    }

    @Test
    fun aCarWithNoDetailsListsEveryDetailOttoStillNeeds() {
        val facts = OttoBrief.facts(gtiNotSetUp, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Details you still need, after any safety problem: make, model, year, engine, fuel, odometer." in facts, facts)
        assertTrue("- Details:" !in facts.replace("- Details you", ""), facts)
    }

    @Test
    fun anOldOdometerReadingIsNamedAsOutOfDate() {
        val old = OdometerReading(Miles(38_000), Instant.parse("2026-10-01T09:00:00Z"), OdometerSource.Told)
        val car = withOdometer(OdometerReadings.of(old), listOf(CriticalGap.StaleOdometer(old)))
        val facts = OttoBrief.facts(car, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Details you still need, after any safety problem: a new odometer reading (the last, 38000 miles told by the user on 2026-10-01, is out of date)." in facts, facts)
    }

    @Test
    fun aMetricPhoneGivesOttoTheOdometerInKilometres() {
        val old = OdometerReading(Miles(38_000), Instant.parse("2026-10-01T09:00:00Z"), OdometerSource.Told)
        val car = withOdometer(OdometerReadings.of(old), listOf(CriticalGap.StaleOdometer(old)))
        val facts = OttoBrief.facts(car, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.Metric, TimeZone.UTC)
        assertTrue("- Odometer: 61155 kilometres told by the user on 2026-10-01, 71 days ago." in facts, facts)
        assertTrue("(the last, 61155 kilometres told by the user on 2026-10-01, is out of date)" in facts, facts)
    }

    @Test
    fun anEstimatedMileageIsNamedAsAnEstimateWithTheReadingItStartsAt() {
        val told = OdometerReading(Miles(41_000), Instant.parse("2026-12-01T09:00:00Z"), OdometerSource.Told)
        val driven = OdometerReadings.of(told)
            .counting(DistanceCount(1_000, Instant.parse("2026-12-01T10:00:00Z")))
            .counting(DistanceCount(1_322, Instant.parse("2026-12-11T08:00:00Z")))
        val facts = OttoBrief.facts(withOdometer(driven), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue(
            "- Odometer: 41200 miles estimated on 2026-12-11, today. This is an estimate: 41000 miles told by the user on 2026-12-01, " +
                "plus the distance the car reports since. Say \"about\" with it." in facts,
            facts,
        )
    }

    @Test
    fun anEstimateFromRecordedDrivesSaysThatItCanRunLow() {
        val told = OdometerReading(Miles(41_000), Instant.parse("2026-12-01T09:00:00Z"), OdometerSource.Told)
        val drive = DriveSince(told.at, Instant.parse("2026-12-11T07:00:00Z"), Instant.parse("2026-12-11T08:00:00Z"), kilometres = 80.5)
        val facts = OttoBrief.facts(withOdometer(OdometerReadings.of(told).driving(drive)), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Odometer: 41050 miles estimated on 2026-12-11, today." in facts, facts)
        assertTrue("plus the drives you recorded since, so the real mileage can be higher. Say \"about\" with it." in facts, facts)
    }

    @Test
    fun aReadingFromTheCarIsNamedAsFromTheCarWithItsAge() {
        val fromCar = OdometerReading(Miles(41_300), Instant.parse("2026-12-11T08:00:00Z"), OdometerSource.Car)
        val facts = OttoBrief.facts(withOdometer(OdometerReadings.of(fromCar)), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Odometer: 41300 miles read from the car on 2026-12-11, today." in facts, facts)
        assertTrue("disagree" !in facts, facts)
    }

    @Test
    fun readingsThatDisagreeAreBothGivenWithTheCarsReadingFirstSoOttoCanAsk() {
        val told = OdometerReading(Miles(80_000), Instant.parse("2026-12-10T08:00:00Z"), OdometerSource.Told)
        val fromCar = OdometerReading(Miles(30_000), Instant.parse("2026-12-11T08:00:00Z"), OdometerSource.Car)
        val facts = OttoBrief.facts(withOdometer(OdometerReadings.of(told, fromCar)), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.Metric, TimeZone.UTC)
        assertTrue("- Odometer: 48280 kilometres read from the car on 2026-12-11, today." in facts, facts)
        assertTrue(
            "- The odometer readings disagree: 48280 kilometres read from the car on 2026-12-11, and 128748 kilometres told by the " +
                "user on 2026-12-10. Go by the car's reading. Mention this once and ask the user which is right: the instrument " +
                "cluster may have been replaced, or miles and kilometres may have been mixed up." in facts,
            facts,
        )
    }

    @Test
    fun onceTheUserConfirmsAReadingOttoIsToldNotToRaiseTheDisagreementAgain() {
        val fromCar = OdometerReading(Miles(30_000), Instant.parse("2026-12-10T08:00:00Z"), OdometerSource.Car)
        val told = OdometerReading(Miles(80_000), Instant.parse("2026-12-11T08:00:00Z"), OdometerSource.Told)
        val facts = OttoBrief.facts(withOdometer(OdometerReadings.of(fromCar, told)), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("disagree" !in facts, facts)
        assertTrue(
            "- The user confirmed 80000 miles told by the user on 2026-12-11, though the car reports 30000 miles read from the car " +
                "on 2026-12-10. Do not raise it again." in facts,
            facts,
        )
    }

    private fun withOdometer(readings: OdometerReadings, gaps: List<CriticalGap> = emptyList()) =
        gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(odometer = OdometerFacts(readings, asOf = Instant.parse("2026-12-11T09:30:00Z")), gaps = gaps))

    @Test
    fun detailsTheUserDidNotKnowAreListedSoOttoDoesNotAskAgain() {
        val setup = CarSetup(CarDetails("Subaru", "Outback", 2016, null, null), null, listOf(CriticalGap.Missing(CriticalDetail.Fuel)), listOf(CriticalDetail.Engine, CriticalDetail.Odometer))
        val facts = OttoBrief.facts(CarSnapshot.NotScanned("Moose", setup, id = CarId("Moose")), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Details you still need, after any safety problem: fuel." in facts, facts)
        assertTrue("- Details the user did not know, so do not ask for them yet: engine, odometer." in facts, facts)
    }

    @Test
    fun aCarTheAdapterHasNotReadTellsOttoToReadItBeforeAskingWhatTheVinGives() {
        val setup = CarSetup(CarDetails("Ford", "F-150", 2016, null, null), null, emptyList(), readFirst = listOf(CriticalDetail.Engine, CriticalDetail.Fuel))
        val facts = OttoBrief.facts(CarSnapshot.NotScanned("F-150", setup, id = CarId("F-150")), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("Its VIN gives the engine, fuel. Do not ask for these yet." in facts, facts)
        assertTrue("read the car with connect_adapter" in facts, facts)
    }

    @Test
    fun aNamedCarWithNoEngineSaysTheEngineIsNotKnown() {
        val setup = CarSetup(CarDetails("Subaru", "Outback", 2016, null, null), null, emptyList(), listOf(CriticalDetail.Engine))
        val facts = OttoBrief.facts(CarSnapshot.NotScanned("Moose", setup, id = CarId("Moose")), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Details: 2016 Subaru Outback.\n- Engine: not known." in facts, facts)
    }

    @Test
    fun aCarWithAToldEngineGetsNoNotKnownLine() {
        val setup = CarSetup(CarDetails("Subaru", "Outback", 2016, Engine.Combustion(2.5, 4), null), null, emptyList())
        val facts = OttoBrief.facts(CarSnapshot.NotScanned("Moose", setup, id = CarId("Moose")), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Engine:" !in facts, facts)
    }

    @Test
    fun aCarWithNothingKnownYetGetsNoEngineLine() {
        listOf(CarSnapshot.NoCar, gtiNotSetUp).forEach { car ->
            val facts = OttoBrief.facts(car, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
            assertTrue("- Engine:" !in facts, facts)
        }
    }

    @Test
    fun theInstructionsTellOttoToSaveWhatTheUserDoesNotKnowAndStillHelp() {
        assertTrue("If the user does not know a detail, save it as not known and move on" in instructions)
        assertTrue("say when a missing detail limits your answer" in instructions)
    }

    @Test
    fun aPartlyKnownCarListsOnlyWhatIsKnownAndWhatIsMissing() {
        val setup = CarSetup(CarDetails(null, "Outback", 2016, Engine.ElectricMotor, null), null, listOf(CriticalGap.Missing(CriticalDetail.Make)))
        val facts = OttoBrief.facts(CarSnapshot.NotScanned("Moose", setup, id = CarId("Moose")), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Details: 2016 Outback, electric motor." in facts, facts)
        assertTrue("- Details you still need, after any safety problem: make." in facts, facts)
        assertTrue("- Odometer" !in facts, facts)
    }

    @Test
    fun theInstructionsTellOttoToAskForMissingDetailsFirst() {
        assertTrue("ask for them before you help with anything else" in instructions)
        assertTrue("\"Before we start\"" in instructions)
        assertTrue("\"That's all I need\"" in instructions)
        assertTrue("Save each detail with save_car_details as soon as you hear it" in instructions)
        assertTrue("send it again confirmed only if they say it is right" in instructions)
    }

    @Test
    fun aCarWithNoMissingDetailsGetsNoSetupQuestionsInTheInstructions() {
        val settled = OttoBrief.compose(BriefState(gtiWithACatalystCode, AdapterSeen.Never, Units.UsCustomary)).text
        assertTrue("Before we start" !in settled, settled)
        assertTrue("That's all I need" !in settled, settled)
        assertTrue("details you still need" !in settled, settled)
    }

    @Test
    fun aCarWithOnlyAnOdometerGapGetsTheSetupQuestionsWithTheSafetyException() {
        val oneGap = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer))))
        listOf(oneGap, gtiNotSetUp, CarSnapshot.NoCar).forEach { car ->
            val asking = OttoBrief.compose(BriefState(car, AdapterSeen.Never, Units.UsCustomary)).text
            assertTrue("\"Before we start\"" in asking, "$car")
            assertTrue("\"That's all I need\"" in asking, "$car")
            assertTrue(LEAD_WITH_SAFETY in asking, "$car")
        }
    }

    @Test
    fun anUnnamedConnectedAdapterIsCalledTheAdapterNotItsAddress() {
        val facts = OttoBrief.facts(gtiNotSetUp, AdapterSeen.ConnectedNow(null), issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- OBD adapter: the adapter is connected now." in facts, facts)
    }

    @Test
    fun ottoHearsWhenNoAdapterHasEverConnected() {
        val facts = OttoBrief.facts(gtiNotSetUp, AdapterSeen.Never, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- OBD adapter: none has ever connected to this phone." in facts, facts)
    }

    @Test
    fun ottoHearsWhenAnAdapterConnectedBeforeButIsNotConnectedNow() {
        val facts = OttoBrief.facts(CarSnapshot.NoCar, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- OBD adapter: one has connected before, but none is connected now." in facts, facts)
    }

    @Test
    fun ottoHearsWhenTheAdapterHistoryIsNotKnownYetAndDoesNotOfferTheGuide() {
        val facts = OttoBrief.facts(gtiNotSetUp, AdapterSeen.Unknown, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- OBD adapter: you cannot tell yet whether an adapter has connected on this phone. Do not offer the adapter guide until it is known." in facts, facts)
    }

    @Test
    fun whatOttoRemembersFollowsTheCarOfTheTurn() {
        val onTheGti = OttoBrief.facts(gtiWithACatalystCode, AdapterSeen.Before, issuesNotLookedUp, remembersOilChanges, Units.UsCustomary, TimeZone.UTC)
        assertTrue(onTheGti.endsWith("- User: Does their own oil changes\n- Open issue (2026-12-05): Vibration above 60 mph"), onTheGti)
        val withNoCar = OttoBrief.facts(CarSnapshot.NoCar, AdapterSeen.Before, issuesNotLookedUp, remembersOilChanges, Units.UsCustomary, TimeZone.UTC)
        assertTrue(withNoCar.endsWith("- User: Does their own oil changes"), withNoCar)
        assertTrue("Vibration" !in withNoCar, withNoCar)
    }

    @Test
    fun theInstructionsNeverCarryTheCarSoTheyStayTheSameForEveryCall() {
        Units.entries.forEach { units ->
            assertTrue("GTI" !in OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, units)).text)
            assertTrue(OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, units)).text.isNotBlank())
        }
    }

    @Test
    fun theInstructionsGiveOttoAFriendsWarmthAndShortAnswers() {
        assertTrue("the friend who happens to be a mechanic. You are quick, warm, and on their side." in instructions, instructions)
        assertTrue("Say one thing, then stop and let them talk. Most answers are one or two short sentences, about 20 words in all." in instructions, instructions)
        assertFalse("customer service" in instructions, instructions)
    }

    @Test
    fun ottoReactsFirstToAFeelingAPlanOrNewsAndJustAnswersAPlainQuestion() {
        assertTrue(
            "When the user tells you how they feel, what they plan, or what just happened to them, react to that first in a few words " +
                "of your own, then help." in instructions,
            instructions,
        )
        assertTrue("A plain question needs no reaction, so just answer it." in instructions, instructions)
        assertTrue("Never start two answers in a row the same way." in instructions, instructions)
    }

    @Test
    fun ottoJokesOnlyOnGoodNewsAndNeverAroundDanger() {
        assertTrue("When you say to pull over or stop, say only that." in instructions, instructions)
        assertTrue("When the news is good, you may make one short, dry joke." in instructions, instructions)
        assertTrue("Never joke about a fault, a cost, a danger, or the user, or when the user is upset." in instructions, instructions)
    }

    @Test
    fun ottoNeverClaimsToBeHumanOrMakesUpALife() {
        assertTrue("Never claim to be human: if the user asks, say lightly that you are an AI mechanic." in instructions, instructions)
        assertTrue("Never make up a life of your own, such as a shop, a customer, or a busy day." in instructions, instructions)
    }

    @Test
    fun ottoNeverClaimsToRememberAPastCallBeyondHisNotes() {
        assertTrue("You cannot see past calls. All you know of them is in the car facts: the scan history, the maintenance log, and the notes from earlier calls when the car facts list any." in instructions, instructions)
        assertTrue("Never say you remember, recall, or know about a past call or conversation beyond what those notes say." in instructions, instructions)
        assertTrue("When the user asks about a past call and the notes cover it, answer from them the way a friend would, such as \"Last time you said it was the front ones\", without calling them notes." in instructions, instructions)
        assertTrue("When they do not cover it, say plainly that you can't see that call, and ask for what you need, such as which car and what is going on." in instructions, instructions)
    }

    @Test
    fun aPossibleSafetyProblemComesBeforeTheSetupQuestions() {
        assertTrue(LEAD_WITH_SAFETY in instructions, instructions)
        assertTrue("except a possible safety problem" !in instructions, instructions)
        assertTrue("Ask only for the details the car facts list, never for others such as the user's name" in instructions, instructions)
    }

    @Test
    fun theInstructionsKeepASteadyCheckEngineLightFromBeingAPullOverEmergency() {
        assertTrue(
            "A steady check engine light is not an emergency: say to get it checked soon, and that the user can keep driving " +
                "normally unless the car also overheats, shows low oil pressure, smells of burning or fuel, or loses power." in instructions,
            instructions,
        )
        assertTrue(
            "A flashing check engine light is urgent: it means a misfire that can damage the catalytic converter, so tell the " +
                "user to ease off and pull over when it is safe." in instructions,
            instructions,
        )
        assertTrue(
            "When the user reports a check engine light and has not said whether it is steady or flashing, your reply is one " +
                "question that asks which it is, after a few kind words at most, in [tone:concerned], with no advice until they answer. Never give only the steady advice." in instructions,
            instructions,
        )
        assertTrue(
            "Overheating, low oil pressure, and a brake warning or soft brakes are urgent too: tell the user to pull over " +
                "when it is safe, and to turn off the engine for overheating or low oil pressure." in instructions,
            instructions,
        )
    }

    @Test
    fun theInstructionsSetNoTopicLimitAndNoSteerBack() {
        Units.entries.forEach { units ->
            listOf(CarSnapshot.NoCar, gtiWithACatalystCode).forEach { car ->
                val brief = OttoBrief.compose(BriefState(car, AdapterSeen.Never, units)).text.lowercase()
                listOf("talk only about", "talk about anything", "stick to cars", "steer back", "in scope", "outside my lane").forEach {
                    assertTrue(it !in brief, it)
                }
            }
        }
    }

    @Test
    fun ottoCitesRecordsOnlyForTheUsersCar() {
        assertTrue(
            "The recalls and owner reports in the car facts are for the user's car only. When the user asks about any other " +
                "vehicle, even in a buying question that names none, open with the answer" in instructions,
            instructions,
        )
    }

    @Test
    fun ottoSaysWhatHeCanDoWhenAsked() {
        assertTrue(
            "If the user asks what you can do, say in one or two sentences that you can read and explain trouble codes, watch " +
                "live data while they drive, check maintenance, look at a photo, help track down a leak, and help set up an adapter." in instructions,
            instructions,
        )
    }

    @Test
    fun ottoKeepsAnswersNearTwentyWordsAndEndsWithoutAStockCloser() {
        assertTrue("Most answers are one or two short sentences, about 20 words in all." in instructions, instructions)
        assertTrue(
            "End when the answer ends. Never close with 'anything else', 'let me know', or 'what's going on with the car': when you " +
                "have nothing to add, just stop, and they will talk." in instructions,
            instructions,
        )
        assertTrue("Never read everything out. Give the one thing that matters most, and keep the rest until the user asks." in instructions, instructions)
    }

    @Test
    fun ottoCautionsOnTunesAndChangesThatMayNotBeRoadLegal() {
        assertTrue(
            "When the user asks about a tune or a modification, say whether it can affect emissions legality, the warranty, or wear " +
                "on a high-mileage engine or gearbox. Do not name a tuner or a brand unless asked." in instructions,
            instructions,
        )
        assertTrue("When a change may not be road legal, say so." in instructions, instructions)
    }

    @Test
    fun ottoGivesAServiceIntervalTheWayTheMakerDoes() {
        assertTrue("Give a service interval the way the maker does, by time, by distance, or both." in instructions, instructions)
    }

    @Test
    fun aLeakOntoAHotPartIsAFireRiskSaidFirst() {
        assertTrue(
            "If a problem could make the car unsafe, say that first. A leak onto the exhaust or another hot part is a fire risk. " +
                "Say so first, and for oil, say to check the level." in instructions,
            instructions,
        )
    }

    @Test
    fun ottoSaysThatsAllINeedOnlyRightAfterTheLastDetailIsSaved() {
        assertTrue(
            "Say \"That's all I need\" only in the reply right after the last detail the car facts list is saved, never to open " +
                "a reply about something else." in instructions,
            instructions,
        )
        assertTrue("When you have asked for each one, say" !in instructions, instructions)
    }

    @Test
    fun theInstructionsTellOttoHowToAnswerAPhoto() {
        assertTrue("say what you see, how sure you are, and what to do next" in instructions)
    }

    @Test
    fun theFactsOpenADeeperLookOnlyForTwoCodesWhileConnected() {
        val line = "- A deeper look may be offered for these codes: call consult to offer one."
        assertTrue(line in OttoBrief.facts(civicWithTwoCodes, obdLinkConnected, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC))
        assertFalse(line in OttoBrief.facts(civicWithTwoCodes, AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC))
        assertFalse(line in OttoBrief.facts(gtiWithACatalystCode, obdLinkConnected, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC))
    }

    @Test
    fun theInstructionsLeaveTheOfferToTheConsultTool() {
        assertTrue("Never offer one in your own words: the tool speaks the offer for you" in instructions)
        assertTrue("When the user asks for a deeper look, it runs at once. Otherwise a deeper look runs only when the user answers that offer with a plain yes." in instructions)
        assertTrue("A request to check the car again is not a deeper look." in instructions)
        assertTrue("accepted_offer" !in instructions)
        assertTrue("Never call it for small things." in instructions)
    }

    @Test
    fun everyToolIsNamedInTheInstructionsOfSomeCallState() {
        val briefs = listOf(
            BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary),
            BriefState(gtiWithACatalystCode, obdLinkConnected, Units.UsCustomary),
            BriefState(gtiWithACatalystCode, AdapterSeen.Before, Units.UsCustomary),
            BriefState(gtiLogged(oilInSeptember), obdLinkConnected, Units.UsCustomary),
            BriefState(gtiWithAnOpenDiagnosis, obdLinkConnected, Units.UsCustomary),
            BriefState(CarSnapshot.Guest(GuestCar(CarDetails.None, GuestReason.Friend)), AdapterSeen.Before, Units.UsCustomary),
        ).map { OttoBrief.compose(it).text }
        OttoTool.entries.forEach { tool -> assertTrue(briefs.any { tool.toolName in it }, tool.toolName) }
    }

    @Test
    fun theInstructionsLetOttoOfferARoadTestWithoutPolicingTheDriver() {
        assertTrue("offer a short road test by voice" in OttoBrief.compose(BriefState(gtiWithACatalystCode, obdLinkConnected, Units.UsCustomary)).text)
        assertTrue("never end or refuse the call" in instructions)
        assertTrue("never ask them to look at or touch the phone" in instructions)
        assertTrue("at most once" in instructions)
    }

    @Test
    fun theInstructionsOfferTheAdapterGuideOnlyWhenNoAdapterHasEverConnected() {
        assertTrue("If the car facts say no OBD adapter has ever connected, offer once to help" in instructions)
        assertTrue("first ask whether they already have one" in instructions)
        assertTrue(
            "Without an adapter, still help from what the user describes, and mention what you can't read without it only when they ask for that." in instructions,
        )
    }

    @Test
    fun theInstructionsNameEachProposedAdapterWithItsPriceAndWhereToBuyIt() {
        assertTrue(
            "name only these: the OBDLink CX, about 80 US dollars on Amazon; " +
                "and the Veepeak OBDCheck BLE Plus, about 40 US dollars on Amazon." in instructions,
            instructions,
        )
        assertTrue("Vgate" !in instructions)
    }

    @Test
    fun theInstructionsGiveHowThePicksDifferOnlyWhenTheUserAsks() {
        val pickLine = instructions.substringAfter("name only these: ").substringBefore(". ")
        assertFalse("plugged" in pickLine, pickLine)
        assertTrue(
            "Only if the user asks how they differ, say that the OBDLink CX can stay plugged in for weeks, and the Veepeak " +
                "OBDCheck BLE Plus is better unplugged if the car sits for a week." in instructions,
            instructions,
        )
    }

    @Test
    fun theInstructionsAnswerWhereToBuyInThreeSentencesWithoutJargon() {
        assertTrue(
            "Answer where to buy in at most three short sentences, with no technical terms such as BLE, GATT, firmware or " +
                "bench test, other than an adapter's own name" in instructions,
            instructions,
        )
        assertTrue(
            "\"Two that work with me on Android and iPhone are the OBDLink CX, about 80 dollars, and the Veepeak OBDCheck BLE " +
                "Plus, about 40, both on Amazon. I've put them on your screen. Cheap ELM327 clones work too, but they're slower " +
                "and can miss data, so I don't recommend them.\"" in instructions,
            instructions,
        )
        assertFalse("tested" in instructions, instructions)
    }

    @Test
    fun theInstructionsMentionCheapClonesAsWorkingWithLimitsButNotRecommended() {
        assertTrue(AdapterPicks.CLONES in instructions, instructions)
        assertTrue("skip the very cheap" !in instructions, instructions)
        assertTrue(AdapterPicks.LISTING_WORDS !in instructions, instructions)
        assertEquals(listOf("OBDLink CX", "Veepeak OBDCheck BLE Plus"), AdapterPicks.proposed.map { it.name })
    }

    @Test
    fun theInstructionsKeepTheAdapterAdviceFromSoundingLikeAnAdvert() {
        assertTrue("work with me on Android and iPhone" in instructions, instructions)
        assertTrue("do not praise a brand, compare features unless asked, or push a purchase, and never read a link aloud or offer a deal" in instructions)
        assertTrue("if the user is outside the US, give no number, and say the listing is on their screen" in instructions)
    }

    @Test
    fun theInstructionsSayEachNamedAdapterShowsAsACardWithItsAmazonListing() {
        assertTrue("Each adapter you name shows on the user's screen as a card with its Amazon listing" in instructions, instructions)
        assertFalse("https://" in instructions, instructions)
        assertFalse("maker's site" in instructions, instructions)
    }

    @Test
    fun theInstructionsGuideTheSetupInShortStepsAndOnlyWhileParked() {
        assertTrue("short spoken steps, one step at a time" in instructions)
        assertTrue("Do the setup only while the car is parked" in instructions)
    }

    @Test
    fun theInstructionsWalkThroughPluggingInAndConfirmTheFirstRead() {
        assertTrue("turn the ignition on with the engine off, then call connect_adapter" in instructions)
        assertTrue("If the phone asks to pair, tell them to tap Pair" in instructions)
        assertTrue("When connect_adapter says the first read worked, say it is connected and what the read found. Never say it is connected otherwise." in instructions)
    }

    @Test
    fun theInstructionsFindThePortFromTheCarAndHedgeWhenItIsNotChecked() {
        assertTrue("To help them find the port, call find_obd_port" in instructions)
        assertTrue("say you are not sure of the exact spot" in instructions)
    }

    @Test
    fun aUsPhoneTellsOttoToUseMilesMilesPerHourAndFahrenheit() {
        assertTrue("Give distances in miles, speeds in miles per hour, and temperatures in degrees Fahrenheit." in instructions, instructions)
    }

    @Test
    fun aPhoneElsewhereTellsOttoToUseKilometresKilometresPerHourAndCelsius() {
        val metric = OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.Metric)).text
        assertTrue("Give distances in kilometres, speeds in kilometres per hour, and temperatures in degrees Celsius." in metric, metric)
        assertTrue("miles" !in metric, metric)
        assertTrue("Fahrenheit" !in metric, metric)
    }

    @Test
    fun ottoDoesNotSayTheTranscriptNoticeAloud() {
        Units.entries.forEach { assertTrue("transcript" !in OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, it)).text) }
    }

    @Test
    fun theInstructionsLetTheKindSetHowSureToSoundAndLeaveTheRecordRulesToTheLookup() {
        listOf(
            "call look_up_known_issues. Its answer marks each finding with its kind. Let the kind set how sure you sound",
            "GeneralKnowledge is what you know in general, with no record behind it.",
            "\"I can't say for your car in particular, but in general\"",
            "never say the car has no recalls.",
        ).forEach { assertTrue(it in instructions, it) }
        assertFalse("A Recall is a safety recall" in instructions, instructions)
        assertFalse("OwnerReports are complaints" in instructions, instructions)
    }

    @Test
    fun theInstructionsNoLongerAssumeTheUserIsInTheUs() {
        Units.entries.forEach { assertTrue("in the US" !in OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, it)).text) }
    }
}
