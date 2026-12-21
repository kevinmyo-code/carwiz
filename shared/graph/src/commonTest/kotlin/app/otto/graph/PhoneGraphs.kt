package app.otto.graph

import app.otto.garage.AdapterRadio
import app.otto.garage.Connection
import app.otto.garage.DriveFiles
import app.otto.garage.NearbyAdapter
import app.otto.garage.PendingLog
import app.otto.garage.RadioReadiness
import app.otto.garage.TextFile
import app.otto.garage.VinDecode
import app.otto.model.Units
import app.otto.obd.ByteLink
import app.otto.obd.DebugLog
import app.otto.voice.MemoryFile
import app.otto.voice.PastCallsFile
import app.otto.voice.UnreadableCopy
import app.otto.voice.VoiceLog
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope

internal fun TestScope.phoneGraph(memory: MemoryFiles?, backend: BackendPorts, appShown: Flow<Boolean> = MutableStateFlow(false)): OttoGraph = OttoGraph(
    GraphScopes(screen = backgroundScope, calls = backgroundScope, work = backgroundScope),
    PhoneFiles(Text(), {}, Text(), DriveTexts(), Calls(), NoCopies(), memory, Text()),
    NoRadio(),
    { VinDecode.UnknownVin },
    backend,
    UserSwitches(MutableStateFlow(true), MutableStateFlow(true)),
    MutableStateFlow(false),
    appShown,
    { Units.ofRegion("US") },
    { _, _, _ -> error("these tests start no call") },
    forgetLeftoverShot = {},
    DebugLog.Off,
    PendingLog(),
    VoiceLog {},
)

internal class Text : TextFile {
    private var text: String? = null

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }
}

internal class Calls : PastCallsFile {
    private var text: String? = null

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }
}

internal class MemoryText : MemoryFile {
    private var text: String? = null

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }

    override suspend fun delete() {
        text = null
    }
}

internal class NoCopies : UnreadableCopy {
    override suspend fun keep(text: String) = Unit

    override suspend fun keptAt(): Instant? = null

    override suspend fun drop() = Unit
}

internal class DriveTexts : DriveFiles {
    private val texts = mutableMapOf<String, String>()

    override suspend fun names(): List<String> = texts.keys.toList()

    override suspend fun read(name: String): String? = texts[name]

    override suspend fun write(name: String, text: String) {
        texts[name] = text
    }

    override suspend fun delete(name: String) {
        texts -= name
    }
}

internal class NoRadio : AdapterRadio {
    override fun readiness(): RadioReadiness = RadioReadiness.Off

    override fun sightings() = emptyFlow<NearbyAdapter>()

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> = error("these tests connect to no adapter")
}
