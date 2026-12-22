package app.otto.ios

import app.otto.voice.CallLength
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import app.otto.voice.PastLine
import app.otto.voice.TranscriptLine
import app.otto.voice.callTime

class PastCallsPageView internal constructor(val calls: PastCallsListView, val toast: PastCallsToastView?, val rateAsk: RateAskView?)

sealed class PastCallsListView

object PastCallsLoadingView : PastCallsListView()

object PastCallsUnreadableView : PastCallsListView()

class PastCallsKeptView internal constructor(val calls: List<PastCallView>) : PastCallsListView()

class PastCallView internal constructor(internal val call: PastCall) {
    val key: String get() = "call-${call.started.toEpochMilliseconds()}"
    val startedSeconds: Double get() = epochSeconds(call.started)
    val car: String? get() = call.car
    val lengthCount: Long get() = CallLength.of(call.length).count
    val lengthInMinutes: Boolean get() = CallLength.of(call.length) is CallLength.Minutes
    val gist: String? get() = call.gist
    val lines: List<PastLineView> = call.lines.map(::PastLineView)
}

class PastLineView internal constructor(line: PastLine) {
    val fromUser: Boolean = line.who == TranscriptLine.Who.User
    val photo: Boolean = line is PastLine.PhotoSent
    val text: String = (line as? PastLine.Said)?.text.orEmpty()
    val clock: String = callTime(line.at)
}

internal fun listView(calls: PastCalls): PastCallsListView = when (calls) {
    PastCalls.Loading -> PastCallsLoadingView
    PastCalls.Unreadable -> PastCallsUnreadableView
    is PastCalls.Kept -> PastCallsKeptView(calls.calls.map(::PastCallView))
}
