package app.otto.ui

import app.otto.cartools.GarageCarTools
import app.otto.voice.AdapterSeen
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.voice.AudioMode
import app.otto.voice.AudioRouting
import app.otto.voice.CarSnapshot
import app.otto.voice.Clip
import app.otto.voice.GuestChecklist
import app.otto.voice.GuestRead
import app.otto.voice.GuestReads
import app.otto.voice.GuestScan
import app.otto.voice.demo.NoOwnCars
import app.otto.voice.GuestVin
import app.otto.voice.id
import app.otto.voice.AdapterSetup
import app.otto.voice.NoAdapterSetup
import app.otto.voice.NoCodeClears
import app.otto.voice.NoDriveHistory
import app.otto.voice.NoDetailsBook
import app.otto.voice.NoMaintenance
import app.otto.voice.NoPortLocations
import app.otto.voice.ReplyAudio
import app.otto.voice.Speaker
import app.otto.voicetest.checkup
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.TimeZone

class RecordingSpeaker : Speaker {
    val clips = mutableListOf<Clip>()
    override val playing = false
    override val untilQuiet = Duration.ZERO

    override fun play(clip: Clip) {
        clips += clip
    }

    override fun play(audio: ReplyAudio) = Unit

    override fun volume(share: Float) = Unit

    override fun stop() = Unit
}

class RecordingRouting : AudioRouting {
    val routed = mutableListOf<AudioMode?>()

    override fun route(mode: AudioMode): Boolean {
        routed += mode
        return true
    }

    override fun release() {
        routed += null
    }
}

class BrokenSpeaker : Speaker {
    override val playing: Boolean get() = error("the speaker failed")

    override val untilQuiet: Duration get() = error("the speaker failed")

    override fun play(clip: Clip) = error("the speaker failed")

    override fun play(audio: ReplyAudio) = error("the speaker failed")

    override fun volume(share: Float) = Unit

    override fun stop() = Unit
}

val noGuestReads = object : GuestReads {
    override suspend fun lookUp(vin: Vin): GuestVin = error("this test looks up no VIN")

    override suspend fun read(checklist: GuestChecklist): GuestRead = error("this test reads no guest car")

    override fun isStillIn(car: GuestScan) = false

    override fun confirmInGuest() = false

    override suspend fun movedToGuest() = Unit

    override suspend fun movedToOwnCar() = Unit
}

fun carTools(car: CarSnapshot = CarSnapshot.NoCar, setup: AdapterSetup = NoAdapterSetup) = GarageCarTools(
    { car },
    { AdapterSeen.Never },
    MutableStateFlow(CallLive.Off),
    NoDetailsBook,
    NoMaintenance,
    setup,
    NoPortLocations,
    { Units.UsCustomary },
    TimeSource.Monotonic,
    frame = { CallRead.NoAdapter },
    tests = { _, _ -> CallRead.NoAdapter },
    now = { Instant.DISTANT_PAST },
    { TimeZone.UTC },
    ownCar = { car.id },
    clearing = NoCodeClears,
    history = NoDriveHistory,
    ownCars = NoOwnCars,
    checkup = checkup(),
)
