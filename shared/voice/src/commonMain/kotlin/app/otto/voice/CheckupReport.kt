package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal object CheckupReport {
    private const val BREAKS_TOLD = 3

    fun lines(facts: Set<CheckupFact>, phone: PhoneKind, state: PhoneState, link: AdapterLinkSeen, live: LiveWindow, now: Instant): List<String> =
        CheckupFact.entries.filter { it in facts }.flatMap { fact ->
            when (fact) {
                CheckupFact.App -> listOf("App version ${state.appVersion}, build ${state.appBuild}, on ${systemOf(phone)} ${state.systemVersion}.")
                CheckupFact.Update -> listOf(update(state.update))
                CheckupFact.Bluetooth -> listOf("Bluetooth permission: ${access(state.bluetooth)}. ${power(state.bluetoothPower)}")
                CheckupFact.Notifications -> listOf("Notifications: ${access(state.notifications)}.")
                CheckupFact.Microphone -> listOf("Microphone: ${access(state.microphone)}.")
                CheckupFact.Battery -> listOfNotNull(battery(state.battery))
                CheckupFact.Link -> listOf(linkNow(link.now))
                CheckupFact.Drops -> breaks(link, now)
                CheckupFact.CarData -> listOf(carData(live))
            }
        }

    private fun systemOf(phone: PhoneKind) = when (phone) {
        PhoneKind.Android -> "Android"
        PhoneKind.Iphone -> "iOS"
    }

    private fun update(waiting: UpdateWaiting) = when (waiting) {
        UpdateWaiting.None -> "The app found no update to get when it last checked."
        UpdateWaiting.Ready -> "An update is ready and not installed yet."
        UpdateWaiting.Required -> "An update is required: this version is too old to keep working."
        UpdateWaiting.NotKnown -> "Update: not known, because the app could not check."
    }

    private fun access(access: PhoneAccess) = when (access) {
        PhoneAccess.Allowed -> "allowed"
        PhoneAccess.NotAllowed -> "not allowed"
        PhoneAccess.NotAsked -> "not asked for yet"
        PhoneAccess.NotKnown -> "not known"
    }

    private fun power(power: BluetoothPower) = when (power) {
        BluetoothPower.On -> "Bluetooth is on."
        BluetoothPower.Off -> "Bluetooth is off."
        BluetoothPower.OnWithLocationOff -> "Bluetooth is on, but location is off, and this Android version finds adapters only with location on."
        BluetoothPower.NotKnown -> "Whether Bluetooth is on is not known."
    }

    private fun battery(limit: BatteryLimit) = when (limit) {
        BatteryLimit.Unrestricted -> "Battery use: unrestricted."
        BatteryLimit.Optimized -> "Battery use: optimized, the usual setting."
        BatteryLimit.Restricted -> "Battery use: restricted, so Android limits the app in the background."
        BatteryLimit.NotKnown -> "Battery use: not known."
        BatteryLimit.NoSuchSetting -> null
    }

    private fun linkNow(now: LinkNow) = when (now) {
        LinkNow.NoAdapter -> "Adapter: none connected, and the app is not looking for one."
        LinkNow.Connecting -> "Adapter: connecting now."
        LinkNow.Connected -> "Adapter: connected now."
        LinkNow.Reconnecting -> "Adapter: not connected. The app is trying to reach it again."
        LinkNow.Paused -> "Adapter: the link is paused while the app is off the screen."
        LinkNow.GaveUpForNow -> "Adapter: not connected. The app could not reach it for a while and stopped trying for now."
        is LinkNow.Stopped -> "Adapter: not connected. The app stopped trying because ${failure(now.why)}."
    }

    private fun failure(why: LinkFailure) = when (why) {
        LinkFailure.BluetoothNotAllowed -> "Bluetooth was not allowed"
        LinkFailure.BluetoothOff -> "Bluetooth was off"
        LinkFailure.LocationOff -> "location was off"
        LinkFailure.CouldNotConnect -> "the phone could not connect to the adapter"
        LinkFailure.NotAnAdapter -> "the device did not act like an OBD adapter"
        LinkFailure.AdapterSilent -> "the adapter connected but did not answer"
        LinkFailure.ClosedAgain -> "the Bluetooth link broke again before the adapter was ready"
        LinkFailure.NotKnown -> "of something the app did not note"
    }

    private fun breaks(link: AdapterLinkSeen, now: Instant): List<String> {
        if (link.breaks.isEmpty()) return listOf("No drop of the adapter's link is noted since the app started or the adapter was changed.")
        val count = if (link.olderForgotten) "at least ${link.breaks.size}" else "${link.breaks.size}"
        val shown = link.breaks.takeLast(BREAKS_TOLD).reversed()
        val newest = if (link.breaks.size > shown.size) ", the newest ${shown.size} here" else ""
        return listOf("Drops of the adapter's link since the app started or the adapter was changed: $count$newest.") + shown.map { broke(it, now) } + CAUSE_NOT_KNOWN
    }

    private fun broke(broke: LinkBreak, now: Instant): String = listOfNotNull(
        "${(now - broke.at).spoken()} ago, ${cause(broke.cause)}.",
        broke.nextTryFailed?.let { "The next try failed: ${failure(it)}." },
        broke.backAt?.let { "It was back after ${(it - broke.at).spoken()}." } ?: "It has not come back since.",
    ).joinToString(" ")

    private fun cause(cause: LinkBreakCause) = when (cause) {
        LinkBreakCause.AdapterStoppedAnswering -> "the adapter stopped answering"
        LinkBreakCause.BluetoothBroke -> "the Bluetooth link broke"
    }

    private fun carData(live: LiveWindow): String {
        val answering = live.state is LiveState.Sampling && live.series.any { series -> series.points.any { it is LivePoint.Value } }
        return if (answering) "The car is answering: live values are coming in." else LiveReport.stateLine(live.state, hasValues = false)
    }

    private fun Duration.spoken(): String = when {
        this < 1.minutes -> counted(inWholeSeconds.coerceAtLeast(1), "second")
        this < 1.hours -> counted(inWholeMinutes, "minute")
        else -> counted(inWholeHours, "hour")
    }

    private fun counted(count: Long, unit: String) = if (count == 1L) "1 $unit" else "$count ${unit}s"

    private const val CAUSE_NOT_KNOWN = "The app cannot tell what made the link drop. Never give a cause as certain."
}
