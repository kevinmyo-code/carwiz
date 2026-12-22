package app.otto.sync

internal class RoundCounts {
    var received = 0
    var unreadable = 0
    var sent = 0
    var deleted = 0
    var tooLarge = 0

    val isQuiet: Boolean get() = received + unreadable + sent + deleted + tooLarge == 0

    override fun toString(): String = "received=$received unreadable=$unreadable sent=$sent deleted=$deleted too_large=$tooLarge"
}
