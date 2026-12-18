package app.otto.gemini

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.ScanHistory
import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.BriefState
import app.otto.voice.CarCode
import app.otto.voice.CarSetup
import app.otto.voice.CarSnapshot
import app.otto.voice.LiveBlock
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.OttoBrief
import app.otto.voice.Recall
import app.otto.voice.ToolOffer
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.datetime.TimeZone

val noLiveData: LiveBlock = LiveBlock.of(LiveWindow(TimeSource.Monotonic.markNow(), LiveState.NoAdapter, emptyList()))

fun scannedWithNothingMissing(car: String, at: Instant, asOf: Instant, codes: List<CarCode>): CarSnapshot.Scanned =
    CarSnapshot.Scanned(car, at, asOf, codes, emptyList(), CarSetup(CarDetails.None, odometer = null, gaps = emptyList()), ScanHistory.ofOneScan(at, codes), id = CarId(car))

fun askedAbout(
    car: CarSnapshot,
    adapter: AdapterSeen,
    conversation: List<ModelMessage>,
    live: LiveBlock = noLiveData,
    recall: Recall = Recall.Off,
    units: Units = Units.UsCustomary,
    knownIssues: String = "- Recalls and owner reports: none loaded in this test.",
): ModelRequest = ModelRequest(
    car,
    OttoBrief.compose(BriefState(car, adapter, units)),
    OttoBrief.facts(car, adapter, knownIssues, recall, units, TimeZone.UTC),
    units,
    conversation,
    live,
    ToolOffer.of(BriefState(car, adapter, units), conversation),
)
