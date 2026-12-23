package app.otto.voice

import kotlin.time.Instant

data class AdapterLinkSeen(val now: LinkNow, val breaks: List<LinkBreak>, val olderForgotten: Boolean)

sealed interface LinkNow {
    data object NoAdapter : LinkNow
    data object Connecting : LinkNow
    data object Connected : LinkNow
    data object Reconnecting : LinkNow
    data object Paused : LinkNow
    data object GaveUpForNow : LinkNow
    data class Stopped(val why: LinkFailure) : LinkNow
}

data class LinkBreak(val at: Instant, val cause: LinkBreakCause, val nextTryFailed: LinkFailure?, val backAt: Instant?)

enum class LinkBreakCause { AdapterStoppedAnswering, BluetoothBroke }

enum class LinkFailure { BluetoothNotAllowed, BluetoothOff, LocationOff, CouldNotConnect, NotAnAdapter, AdapterSilent, ClosedAgain, NotKnown }
