package app.otto.voice

import app.otto.model.Units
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
