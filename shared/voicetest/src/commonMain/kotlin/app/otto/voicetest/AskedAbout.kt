package app.otto.voicetest

import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.BriefState
import app.otto.voice.CarSnapshot
import app.otto.voice.LiveBlock
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.OttoBrief
import app.otto.voice.Recall
import app.otto.voice.ToolOffer
import kotlinx.datetime.TimeZone

fun askedAbout(
    car: CarSnapshot,
    adapter: AdapterSeen,
    conversation: List<ModelMessage>,
    live: LiveBlock = noLiveData,
    recall: Recall = Recall.Off,
    units: Units = Units.UsCustomary,
    knownIssues: String = noIssueRecords,
): ModelRequest = ModelRequest(
    car,
    OttoBrief.compose(BriefState(car, adapter, units)),
    OttoBrief.facts(car, adapter, knownIssues, recall, units, TimeZone.UTC),
    units,
    conversation,
    live,
    ToolOffer.of(BriefState(car, adapter, units), conversation),
)
