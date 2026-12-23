package app.otto.graph

import app.otto.backend.TokenStore
import app.otto.garage.AdapterRadio
import app.otto.garage.CarLeftover
import app.otto.garage.Connection
import app.otto.garage.DriveFiles
import app.otto.garage.LogBatch
import app.otto.garage.LogDelete
import app.otto.garage.LogSent
import app.otto.garage.LogUploads
import app.otto.garage.NearbyAdapter
import app.otto.garage.PendingLog
import app.otto.garage.RadioReadiness
import app.otto.garage.TextFile
import app.otto.garage.VinDecode
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.ByteLink
import app.otto.obd.DebugLog
import app.otto.voice.CallRating
import app.otto.voice.MemoryFile
import app.otto.voice.PastCall
import app.otto.voice.PastCallsFile
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptUploads
import app.otto.voice.UnreadableCopy
import app.otto.voice.VoiceLog
import app.otto.voicetest.FakePhoneSetup
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope

fun TestScope.phoneGraph(files: PhoneFiles, backend: BackendPorts, log: DebugLog = DebugLog.Off, appShown: Flow<Boolean> = MutableStateFlow(false), removeCarPhoto: suspend (CarId) -> Unit = {}): OttoGraph = OttoGraph(
    GraphScopes(screen = backgroundScope, calls = backgroundScope, work = backgroundScope),
    files,
    NoRadio(),
    FakePhoneSetup(),
    OTTO_VERSION,
    { VinDecode.UnknownVin },
    backend,
    UserSwitches(MutableStateFlow(true), MutableStateFlow(true), MutableStateFlow(true), MutableStateFlow(true), oneVoice()) { error("these tests change no setting") },
    MutableStateFlow(false),
    appShown,
    { Units.ofRegion("US") },
    { _, _, _ -> error("these tests start no call") },
    forgetLeftoverShot = {},
    mapOf(CarLeftover.Photo to removeCarPhoto),
    log,
    PendingLog(),
    VoiceLog {},
)

class Text(var text: String? = null) : TextFile {
    var writing: suspend () -> Unit = {}

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        writing()
        this.text = text
    }
}

class Calls : PastCallsFile {
    var writing: suspend () -> Unit = {}
    private var text: String? = null

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        writing()
        this.text = text
    }
}

class Memory(var text: String? = null) : MemoryFile {
    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }

    override suspend fun delete() {
        text = null
    }
}

class Unreadable(var text: String? = null) : UnreadableCopy {
    override suspend fun keep(text: String) {
        this.text = text
    }

    override suspend fun keptAt(): Instant? = null

    override suspend fun drop() {
        text = null
    }
}

class Drives(val texts: MutableMap<String, String> = mutableMapOf()) : DriveFiles {
    override suspend fun names(): List<String> = texts.keys.toList()

    override suspend fun read(name: String): String? = texts[name]

    override suspend fun write(name: String, text: String) {
        texts[name] = text
    }

    override suspend fun delete(name: String) {
        texts.remove(name)
    }
}

class CountedUploads : TranscriptUploads {
    var asked = 0
    val ratings = mutableListOf<CallRating.Told>()

    override suspend fun upload(call: PastCall): ServerAnswer {
        asked++
        return ServerAnswer.Done
    }

    override suspend fun rate(started: Instant, rating: CallRating.Told): ServerAnswer {
        ratings += rating
        return ServerAnswer.Done
    }

    override suspend fun delete(started: Instant): ServerAnswer = ServerAnswer.Done

    override suspend fun deleteAll(): ServerAnswer = ServerAnswer.Done
}

object NoToken : TokenStore {
    override fun read(): String? = null

    override fun write(token: String) = Unit

    override fun clear() = Unit
}

class CountedLogs : LogUploads {
    var asked = 0
    var deletes = 0

    override suspend fun upload(batch: LogBatch): LogSent {
        asked++
        return LogSent.Stored
    }

    override suspend fun deleteAll(): LogDelete {
        deletes++
        return LogDelete.Done
    }
}

private class NoRadio : AdapterRadio {
    override fun readiness(): RadioReadiness = RadioReadiness.Off

    override fun sightings() = emptyFlow<NearbyAdapter>()

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> = error("these tests connect to no adapter")
}
