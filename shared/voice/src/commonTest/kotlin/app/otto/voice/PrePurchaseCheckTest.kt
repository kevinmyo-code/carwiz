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
        stored = emptyList(),
        permanent = emptyList(),
        kilometresSinceCleared = Measured.Value(12.0),
        warmUpsSinceCleared = Measured.Value(3.0),
        monitors = MonitorTally(incomplete = 3, supported = 8),
    )
    private val longAgo = PrePurchaseRead(
        stored = emptyList(),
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

    private fun signs(read: PrePurchaseRead) = (RecentClear.check(read) as? ClearCheck.Signs)?.signs.orEmpty()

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
        assertTrue("then call connect_adapter" in buying, buying)
        assertFalse('"' in buying || "check it over" in buying, buying)
        assertFalse(CallCarTools.CHECK_IT_OVER in friend, friend)
    }

    @Test
    fun aBuyingReadWithARecentClearLeadsWithIt() = runTest {
        val lines = factsAfterARead("buying").first.lines()
        val guestCar = lines.indexOfFirst { it.startsWith("- Guest car (a car the user may buy") }
        assertEquals(
            "- Lead with this: the codes look cleared recently: 7 miles driven and 3 warm-ups since the codes were cleared, and 3 of 8 readiness monitors " +
                "not complete. A recent clear can hide a fault that has not set its code again yet, so no codes now does not mean no faults. " +
                PrePurchaseFacts.INSPECTION_IN_LEAD,
            lines[guestCar + 1],
        )
        assertFalse(GuestCarFacts.INSPECTION in lines, lines.joinToString("\n"))
        assertTrue(lines.indexOfFirst { it.startsWith("- Trouble codes:") } > guestCar + 1, lines.joinToString("\n"))
    }

    @Test
    fun aPermanentCodeWithNoStoredCodeLeadsAndSaysWhyItMatters() = runTest {
        val lines = factsAfterARead("buying", scan.copy(codes = listOf(catalyst), prePurchase = longAgo.copy(permanent = listOf(catalyst)))).first.lines()
        val guestCar = lines.indexOfFirst { it.startsWith("- Guest car (a car the user may buy") }
        assertEquals(
            "- Lead with this: P0420 (Catalyst System Efficiency Below Threshold (Bank 1)) is a permanent code with no stored code. " + PrePurchaseFacts.WHY_PERMANENT + " " +
                PrePurchaseFacts.INSPECTION_IN_LEAD,
            lines[guestCar + 1],
        )
        assertFalse(GuestCarFacts.INSPECTION in lines, lines.joinToString("\n"))
        assertFalse(lines.any { it.startsWith("- Permanent codes:") }, lines.joinToString("\n"))
    }

    @Test
    fun aCarToBuyWithNoReadYetStillGetsTheInspectionLine() = runTest {
        val tools = CallCarTools(garage, FakeGuestReads(GuestRead.Read(scan)), { TimeZone.UTC })
        tools.run(anotherCar("buying"), issues)
        val facts = OttoBrief.facts(tools.car(), tools.adapter(), "", Recall(emptyList(), emptyList()), Units.UsCustomary, TimeZone.UTC)
        assertTrue(GuestCarFacts.INSPECTION in facts && GuestCarFacts.NO_VERDICT in facts, facts)
        assertFalse("inspection" in GuestCarFacts.NO_VERDICT, GuestCarFacts.NO_VERDICT)
    }

    @Test
    fun aBuyingReadGivesThePermanentCodesTheOdometerAndTheNoVerdictRule() = runTest {
        val facts = factsAfterARead("buying", scan.copy(prePurchase = longAgo.copy(stored = listOf(catalyst), permanent = listOf(catalyst)))).first
        assertTrue("- Permanent codes: P0420 (Catalyst System Efficiency Below Threshold (Bank 1)). ${PrePurchaseFacts.WHY_PERMANENT}" in facts, facts)
        assertTrue(
            "- Recent clear check: 2485 miles driven and 120 warm-ups since the codes were cleared, and 0 of 8 readiness monitors not " +
                "complete. No sign of a recent clear." in facts,
            facts,
        )
        assertTrue("- Odometer, read from the car just now: 61235 miles. Ask the user to compare it with the dashboard." in facts, facts)
        assertTrue(GuestCarFacts.NO_VERDICT in facts, facts)
        assertTrue(GuestCarFacts.INSPECTION in facts, facts)
        assertFalse("Lead with this" in facts, facts)
    }

    @Test
    fun aFriendsCarGetsNoChecklistLinesEvenWhenTheReadHoldsThem() = runTest {
        val facts = factsAfterARead("friend").first
        listOf("Lead with this", "Permanent codes", "Recent clear check", "dashboard", GuestCarFacts.NO_VERDICT, GuestCarFacts.INSPECTION).forEach {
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
            "- Recent clear check: distance not read (the car's computer did not answer that request; it may not support it) and " +
                "warm-ups not read (the car's computer did not answer that request; it may not support it) since the codes were cleared" in facts,
            facts,
        )
        assertFalse(" 0 miles" in facts || "0 warm-ups" in facts, facts)
    }

    @Test
    fun nothingReadForTheClearCheckSaysItCouldNotCheckNeverNoSign() = runTest {
        val notRead = Measured.Failed("the car's computer did not answer that request; it may not support it")
        val unread = longAgo.copy(kilometresSinceCleared = notRead, warmUpsSinceCleared = notRead, monitors = null)
        assertEquals(ClearCheck.NotChecked, RecentClear.check(unread))
        val facts = factsAfterARead("buying", scan.copy(prePurchase = unread)).first
        assertTrue("and the readiness monitors not read. Could not check for a recent clear.\n" in facts, facts)
        assertFalse("No sign of a recent clear" in facts, facts)
    }

    @Test
    fun aClearCheckWithSomeValuesUnreadSaysItWasPartial() = runTest {
        val notRead = Measured.Failed("the car's computer did not answer that request; it may not support it")
        val distanceOnly = longAgo.copy(warmUpsSinceCleared = notRead)
        assertEquals(ClearCheck.NoSigns(partial = true), RecentClear.check(distanceOnly))
        val facts = factsAfterARead("buying", scan.copy(prePurchase = distanceOnly)).first
        assertTrue("and 0 of 8 readiness monitors not complete. The check was partial: no sign of a recent clear in what was read.\n" in facts, facts)
    }

    @Test
    fun countsAtTheirCapAreSaidAsAtLeast() = runTest {
        val capped = longAgo.copy(kilometresSinceCleared = Measured.Value(65_535.0, atLeast = true), warmUpsSinceCleared = Measured.Value(255.0, atLeast = true))
        val facts = factsAfterARead("buying", scan.copy(prePurchase = capped)).first
        assertTrue("- Recent clear check: at least 40722 miles driven and at least 255 warm-ups since the codes were cleared" in facts, facts)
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
    fun incompleteMonitorsAloneAreNeverASign() {
        val most = longAgo.copy(monitors = MonitorTally(incomplete = 6, supported = 8))
        assertEquals(ClearCheck.NoSigns(partial = false), RecentClear.check(most))
        val notRead = Measured.Failed("the car's computer did not answer that request; it may not support it")
        val monitorsOnly = most.copy(kilometresSinceCleared = notRead, warmUpsSinceCleared = notRead)
        assertEquals(ClearCheck.NotChecked, RecentClear.check(monitorsOnly))
    }

    @Test
    fun zeroDistanceAndZeroWarmUpsAreSignsWhenTheCarReportsThem() {
        val justCleared = longAgo.copy(kilometresSinceCleared = Measured.Value(0.0), warmUpsSinceCleared = Measured.Value(0.0))
        assertEquals(listOf(ClearSign.ShortDistance(0.0), ClearSign.FewWarmUps(0.0)), signs(justCleared))
    }
}
