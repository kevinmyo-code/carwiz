package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class PrePurchaseCheckTest {
    private val garage = FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.ConnectedNow("OBDLink CX"))
    private val issues = KnownIssues(FakeVehicleKnowledge())
    private val connect = ModelEvent.ToolCall("connect_adapter", emptyMap())
    private val catalyst = CarCode("P0420", "Catalyst System Efficiency Below Threshold (Bank 1)")
    private val recentlyCleared = PrePurchaseRead(
        permanent = emptyList(),
        kilometresSinceCleared = Measured.Value(12.0),
        warmUpsSinceCleared = Measured.Value(3.0),
        monitors = MonitorTally(incomplete = 3, supported = 8),
    )
    private val longAgo = PrePurchaseRead(
        permanent = emptyList(),
        kilometresSinceCleared = Measured.Value(4_000.0),
        warmUpsSinceCleared = Measured.Value(120.0),
        monitors = MonitorTally(incomplete = 0, supported = 8),
    )
    private val scan = GuestScan(
        at = Instant.parse("2026-12-14T15:00:00Z"),
        decoded = CarDetails("Toyota", "Camry", 2017, null, null),
        codes = emptyList(),
        notRead = emptyList(),
        frame = StoredFrame.NoneStored,
        odometerKilometres = Measured.Value(98_548.0),
        prePurchase = recentlyCleared,
    )

    private fun anotherCar(reason: String) = ModelEvent.ToolCall("use_another_car", mapOf("make" to "Toyota", "model" to "Camry", "reason" to reason))

    private suspend fun factsAfterARead(reason: String, read: GuestScan = scan): Pair<String, FakeGuestReads> {
        val reads = FakeGuestReads(GuestRead.Read(read))
        val tools = CallCarTools(garage, reads, { TimeZone.UTC })
        tools.run(anotherCar(reason), issues)
        tools.run(connect, issues)
        return OttoBrief.facts(tools.car(), tools.adapter(), "", Recall(emptyList(), emptyList()), Units.UsCustomary, TimeZone.UTC) to reads
    }

    private fun signs(read: PrePurchaseRead) = RecentClear.signs(read)

    @Test
    fun aBuyingGuestAsksForThePrePurchaseReadsAndAFriendDoesNot() = runTest {
        assertEquals(listOf(GuestChecklist.PrePurchase), factsAfterARead("buying").second.checklists)
        assertEquals(listOf(GuestChecklist.None), factsAfterARead("friend").second.checklists)
    }

    @Test
    fun switchingToACarToBuyGivesOttoTheFirstWordsBeforeTheRead() = runTest {
        val buying = CallCarTools(garage, FakeGuestReads(GuestRead.Read(scan)), { TimeZone.UTC }).run(anotherCar("buying"), issues).told
        val friend = CallCarTools(garage, FakeGuestReads(GuestRead.Read(scan)), { TimeZone.UTC }).run(anotherCar("friend"), issues).told
        assertTrue(buying.endsWith(CallCarTools.CHECK_IT_OVER), buying)
        assertTrue("\"Let's check it over. I'll read the codes, whether they were cleared recently, and the mileage. Give me a moment.\"" in buying, buying)
        assertFalse("check it over" in friend, friend)
    }

    @Test
    fun aBuyingReadWithARecentClearLeadsWithIt() = runTest {
        val lines = factsAfterARead("buying").first.lines()
        val guestCar = lines.indexOfFirst { it.startsWith("- Guest car (a car the user may buy") }
        assertEquals(
            "- Lead with this: the codes look cleared recently: 7 miles driven and 3 warm-ups since the codes were cleared, and 3 of 8 readiness monitors " +
                "not complete. A recent clear can hide a fault that has not set its code again yet, so no codes now does not mean no faults.",
            lines[guestCar + 1],
        )
        assertTrue(lines.indexOfFirst { it.startsWith("- Trouble codes:") } > guestCar + 1, lines.joinToString("\n"))
    }

    @Test
    fun aBuyingReadGivesThePermanentCodesTheOdometerAndTheNoVerdictRule() = runTest {
        val facts = factsAfterARead("buying", scan.copy(prePurchase = longAgo.copy(permanent = listOf(catalyst)))).first
        assertTrue(
            "- Permanent codes: P0420 (Catalyst System Efficiency Below Threshold (Bank 1)). The car keeps a permanent code through a clear until its own " +
                "test passes, so each one is a fault that survived any clear, even with no stored code." in facts,
            facts,
        )
        assertTrue(
            "- Since the codes were last cleared: 2485 miles driven and 120 warm-ups since the codes were cleared, and 0 of 8 readiness monitors not " +
                "complete. No sign of a recent clear." in facts,
            facts,
        )
        assertTrue("- Odometer, read from the car just now: 61235 miles. Ask the user to compare it with the dashboard." in facts, facts)
        assertTrue(GuestCarFacts.NO_VERDICT in facts, facts)
        assertFalse("Lead with this" in facts, facts)
    }

    @Test
    fun aFriendsCarGetsNoChecklistLinesEvenWhenTheReadHoldsThem() = runTest {
        val facts = factsAfterARead("friend").first
        listOf("Lead with this", "Permanent codes", "codes were last cleared", "dashboard", GuestCarFacts.NO_VERDICT).forEach {
            assertFalse(it in facts, "$it\n$facts")
        }
        assertTrue("- Odometer, read from the car just now: 61235 miles.\n" in facts, facts)
    }

    @Test
    fun aBuyingReadWithoutTheCheckSaysSoAndOffersToReadAgain() = runTest {
        val facts = factsAfterARead("buying", scan.copy(prePurchase = null)).first
        assertTrue("- This read did not check whether the codes were cleared recently. Call connect_adapter to read the car again with that check." in facts, facts)
    }

    @Test
    fun pidsTheCarDoesNotSupportAreNotReadNeverZero() = runTest {
        val unsupported = longAgo.copy(
            kilometresSinceCleared = Measured.Failed("the car's computer did not answer that request; it may not support it"),
            warmUpsSinceCleared = Measured.Failed("the car's computer did not answer that request; it may not support it"),
        )
        assertEquals(emptyList(), signs(unsupported))
        val facts = factsAfterARead("buying", scan.copy(prePurchase = unsupported)).first
        assertTrue(
            "- Since the codes were last cleared: distance not read (the car's computer did not answer that request; it may not support it) and " +
                "warm-ups not read (the car's computer did not answer that request; it may not support it) since the codes were cleared" in facts,
            facts,
        )
        assertFalse(" 0 miles" in facts || "0 warm-ups" in facts, facts)
    }

    @Test
    fun aShortDistanceSinceTheClearIsASignJustBelowTheLimit() {
        assertEquals(listOf<ClearSign>(ClearSign.ShortDistance(159.0)), signs(longAgo.copy(kilometresSinceCleared = Measured.Value(159.0))))
        assertEquals(emptyList(), signs(longAgo.copy(kilometresSinceCleared = Measured.Value(RecentClear.KILOMETRES_UNDER))))
    }

    @Test
    fun fewWarmUpsSinceTheClearIsASignJustBelowTheLimit() {
        assertEquals(listOf<ClearSign>(ClearSign.FewWarmUps(9.0)), signs(longAgo.copy(warmUpsSinceCleared = Measured.Value(9.0))))
        assertEquals(emptyList(), signs(longAgo.copy(warmUpsSinceCleared = Measured.Value(RecentClear.WARM_UPS_UNDER))))
    }

    @Test
    fun twoIncompleteMonitorsAreASignAndOneIsNot() {
        val two = MonitorTally(incomplete = 2, supported = 8)
        assertEquals(listOf<ClearSign>(ClearSign.MonitorsIncomplete(two)), signs(longAgo.copy(monitors = two)))
        assertEquals(emptyList(), signs(longAgo.copy(monitors = MonitorTally(incomplete = 1, supported = 8))))
        assertEquals(emptyList(), signs(longAgo.copy(monitors = null)))
    }

    @Test
    fun zeroDistanceAndZeroWarmUpsAreSignsWhenTheCarReportsThem() {
        val justCleared = longAgo.copy(kilometresSinceCleared = Measured.Value(0.0), warmUpsSinceCleared = Measured.Value(0.0))
        assertEquals(listOf(ClearSign.ShortDistance(0.0), ClearSign.FewWarmUps(0.0)), signs(justCleared))
    }
}
