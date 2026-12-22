package app.otto.garage

import app.otto.obd.ByteLink
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class FakeRadio(
    var readiness: RadioReadiness = RadioReadiness.Ready,
    var sightings: Flow<NearbyAdapter> = emptyFlow(),
    private val now: () -> Long = { 0 },
) : AdapterRadio {
    var refuse: ScanProblem? = null
    var connectTakes: Duration = Duration.ZERO
    var closeTakes: Duration = Duration.ZERO
    var replies: Map<String, String> = healthyCar
    var slowReplies: SlowReplies? = null
    var afterSent: Map<String, Map<String, String>> = emptyMap()
    var carriedBy: suspend (FakeElmLink) -> ByteLink = { it }
    val connected = mutableListOf<NearbyAdapter>()
    val attemptsAt = mutableListOf<Long>()
    val links = mutableListOf<FakeElmLink>()
    val closed = mutableListOf<FakeElmLink>()

    override fun readiness() = readiness

    override fun sightings() = sightings

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> {
        connected += adapter
        attemptsAt += now()
        delay(connectTakes)
        refuse?.let { return Connection.Failed(it) }
        val link = FakeElmLink(replies, slowReplies = slowReplies, afterSent = afterSent).also(links::add)
        val used = try {
            use(carriedBy(link))
        } finally {
            closed += link
        }
        delay(closeTakes)
        return Connection.Open(used)
    }
}
