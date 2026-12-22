package app.otto.garage

import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AdapterLinkTryNowTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val inUse = MutableStateFlow(false)
    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private suspend fun TestScope.awayForFiveMinutes(): Pair<FakeRadio, AdapterLink> {
        val (radio, link) = openLink(log, inUse = inUse)
        link.scan(obdLink, known = null)
        radio.connectTakes = 12.seconds
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.single().drop()
        delay(5.minutes)
        assertIs<LinkState.Reconnecting>(link.state.value)
        return radio to link
    }

    private suspend fun untilATryRuns(radio: FakeRadio) {
        val tried = radio.attemptsAt.size
        while (radio.attemptsAt.size == tried) delay(1.seconds)
        delay(1.seconds)
    }

    private fun gapsAfter(radio: FakeRadio, tried: Int) = gapsInSeconds(radio).drop(tried)

    @Test
    fun comingIntoUseWhileATryRunsStartsTheWaitsAgainWhenThatTryFails() = runTest {
        val (radio, _) = awayForFiveMinutes()
        untilATryRuns(radio)
        val tried = radio.attemptsAt.size
        inUse.value = true
        delay(1.minutes)
        assertEquals(listOf(12L + 5L, 12L + 10L), gapsAfter(radio, tried - 1).take(2))
    }

    @Test
    fun beingSeenNearbyStartsTheWaitsAgainAfterTheTryItAsksFor() = runTest {
        val (radio, link) = awayForFiveMinutes()
        val tried = radio.attemptsAt.size
        link.nearby("00:11")
        delay(1.minutes)
        assertEquals(listOf(12L + 5L, 12L + 10L), gapsAfter(radio, tried).take(2))
    }

    @Test
    fun aTryNowGoesOnCountingTheTries() = runTest {
        val (_, link) = awayForFiveMinutes()
        val before = assertIs<LinkState.Reconnecting>(link.state.value).attempt
        link.nearby("00:11")
        delay(13.seconds)
        assertEquals(LinkState.Reconnecting(obdLink, attempt = before + 1), link.state.value)
        assertTrue("Otto/Ble link 00:11 attempt ${before + 1} in 5s after CouldNotConnect" in lines, lines.joinToString("\n"))
    }

    @Test
    fun beingSeenNearbyStartsTheTenMinutesBeforeSleepAgain() = runTest {
        val (_, link) = awayForFiveMinutes()
        delay(4.minutes)
        link.nearby("00:11")
        delay(9.minutes)
        assertIs<LinkState.Reconnecting>(link.state.value)
        delay(4.minutes)
        assertEquals(LinkState.Asleep(obdLink), link.state.value)
    }

    @Test
    fun usingTheHeldAdapterWhileItReconnectsTriesAtOnce() = runTest {
        val (radio, link) = awayForFiveMinutes()
        radio.refuse = null
        radio.connectTakes = 1.seconds
        link.use(obdLink, known = null)
        delay(2.seconds)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
    }

    @Test
    fun askingForATryWhileConnectedLeavesTheFirstWaitAfterADropAlone() = runTest {
        val (radio, link) = openLink(log, inUse = inUse)
        link.scan(obdLink, known = null)
        link.nearby("00:11")
        delay(1.minutes)
        radio.links.single().drop()
        runCurrent()
        val dropped = testScheduler.currentTime
        delay(1.minutes)
        assertEquals(2, radio.attemptsAt.size)
        assertEquals(dropped + 5_000, radio.attemptsAt.last())
    }
}
