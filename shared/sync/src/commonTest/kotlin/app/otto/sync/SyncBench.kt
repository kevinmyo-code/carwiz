package app.otto.sync

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
abstract class SyncBench {
    val server = FakeSyncServer()
    val garage = FakeStore(StoreName.Garage)
    val memory = FakeStore(StoreName.Memory)
    val signedIn = MutableStateFlow(true)
    val shown = MutableStateFlow(true)
    val callUp = MutableStateFlow(false)
    val log = mutableListOf<String>()
    var timesSignedOut = 0
    var signedOut: suspend () -> Unit = { timesSignedOut++ }

    val sync = AccountSync(
        listOf(garage, memory), server, FakeCipher(), "build-1", signedIn, shown, callUp, { signedOut() }, { log += it },
    )

    val fact = partKey("fact", "1")
    val car = partKey("car", "1")
    val offline: SyncAnswer<Nothing> = SyncAnswer.Failed("network")

    fun TestScope.starts() {
        backgroundScope.launch { sync.run() }
        runCurrent()
    }

    fun TestScope.passes(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    fun TestScope.requestsAfter(time: Duration): Int {
        val before = server.requests
        passes(time)
        return server.requests - before
    }

    fun TestScope.waitsForTheNextRound(): Duration {
        val before = server.requests
        val from = currentTime
        while (server.requests == before && currentTime - from < 3.hours.inWholeMilliseconds) passes(1.seconds)
        return (currentTime - from).milliseconds
    }

    fun live() = StoreName.entries.sumOf { server.live(it).size }
}
