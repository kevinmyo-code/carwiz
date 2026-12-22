package app.otto.garage

import app.otto.obd.DebugLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

internal fun TestScope.openLink(
    log: DebugLog,
    allowed: Flow<Boolean> = flowOf(true),
    inUse: StateFlow<Boolean> = MutableStateFlow(false),
    drops: LinkDrops = LinkDrops { at(0) },
): Pair<FakeRadio, AdapterLink> {
    val start = testScheduler.timeSource.markNow()
    val radio = FakeRadio(now = { start.elapsedNow().inWholeMilliseconds })
    val link = AdapterLink(radio, testScheduler.timeSource, drops, log, allowed, listOf(inUse))
    backgroundScope.launch { link.run() }
    return radio to link
}

internal fun gapsInSeconds(radio: FakeRadio) = radio.attemptsAt.zipWithNext { a, b -> (b - a) / 1_000 }
