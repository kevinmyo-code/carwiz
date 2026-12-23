package app.otto.cartools

import app.otto.garage.LinkDrop
import app.otto.garage.LinkDrops
import app.otto.garage.LinkState
import app.otto.garage.ScanProblem
import app.otto.obd.LinkEnd
import app.otto.voice.AdapterLinkSeen
import app.otto.voice.LinkBreak
import app.otto.voice.LinkBreakCause
import app.otto.voice.LinkFailure
import app.otto.voice.LinkNow

fun adapterLinkSeen(state: LinkState, drops: List<LinkDrop>): AdapterLinkSeen =
    AdapterLinkSeen(linkNow(state), drops.map(::linkBreak), olderForgotten = drops.size == LinkDrops.KEPT)

private fun linkNow(state: LinkState): LinkNow = when (state) {
    LinkState.Idle -> LinkNow.NoAdapter
    is LinkState.Connecting -> LinkNow.Connecting
    is LinkState.Connected -> LinkNow.Connected
    is LinkState.Reconnecting -> LinkNow.Reconnecting
    is LinkState.Paused -> LinkNow.Paused
    is LinkState.Asleep -> LinkNow.GaveUpForNow
    is LinkState.Lost -> LinkNow.Stopped(linkFailure(state.problem))
}

private fun linkBreak(drop: LinkDrop) = LinkBreak(drop.at, cause(drop.end), drop.nextTryFailed?.let(::linkFailure), drop.backAt)

private fun cause(end: LinkEnd): LinkBreakCause = when (end) {
    LinkEnd.AdapterStoppedAnswering -> LinkBreakCause.AdapterStoppedAnswering
    LinkEnd.BluetoothBroke -> LinkBreakCause.BluetoothBroke
}

private fun linkFailure(problem: ScanProblem): LinkFailure = when (problem) {
    ScanProblem.NotAllowed -> LinkFailure.BluetoothNotAllowed
    ScanProblem.BluetoothOff -> LinkFailure.BluetoothOff
    ScanProblem.LocationOff -> LinkFailure.LocationOff
    ScanProblem.CouldNotConnect -> LinkFailure.CouldNotConnect
    ScanProblem.NotAnAdapter -> LinkFailure.NotAnAdapter
    ScanProblem.AdapterSilent -> LinkFailure.AdapterSilent
    ScanProblem.LinkLost -> LinkFailure.ClosedAgain
    ScanProblem.NoAdapterFound, ScanProblem.NoCar, ScanProblem.NewStandard, ScanProblem.Paused -> LinkFailure.NotKnown
}
