package app.otto.voice

import app.otto.model.Units
import kotlin.math.roundToInt

internal object PrePurchaseFacts {
    fun lead(guest: GuestCar, units: Units): List<String> =
        listOfNotNull(checked(guest)?.takeIf { RecentClear.signs(it).isNotEmpty() }?.let { "- Lead with this: the codes look cleared recently: ${clearWords(it, units)}. $HIDDEN_FAULT" })

    fun findings(guest: GuestCar, units: Units): List<String> {
        if (guest.scan == null || !checking(guest)) return emptyList()
        val read = checked(guest) ?: return listOf(NOT_CHECKED)
        return listOfNotNull(
            permanentLine(read.permanent),
            "- Since the codes were last cleared: ${clearWords(read, units)}. No sign of a recent clear.".takeIf { RecentClear.signs(read).isEmpty() },
        )
    }

    fun odometerLine(guest: GuestCar, units: Units): String? {
        val scan = guest.scan ?: return null
        return when (val odometer = scan.odometerKilometres) {
            is Measured.Value -> "- Odometer, read from the car just now: ${distance(odometer.value, units)}." + (if (checking(guest)) " $COMPARE_DASHBOARD" else "")
            is Measured.Failed -> "- Odometer: not read (${odometer.reason}). Ask the user what the dashboard shows.".takeIf { checking(guest) }
        }
    }

    private fun checking(guest: GuestCar): Boolean = guest.reason.checklist == GuestChecklist.PrePurchase

    private fun checked(guest: GuestCar): PrePurchaseRead? = guest.scan?.prePurchase?.takeIf { checking(guest) }

    private fun permanentLine(permanent: List<CarCode>?): String? = when {
        permanent == null -> null
        permanent.isEmpty() -> "- Permanent codes: none."
        else -> "- Permanent codes: ${ScanFacts.codesSaid(permanent)}. $SURVIVES_A_CLEAR"
    }

    private fun clearWords(read: PrePurchaseRead, units: Units): String = listOf(
        read.kilometresSinceCleared.words("distance") { "${distance(it, units)} driven" },
        read.warmUpsSinceCleared.words("warm-ups") { warmUps(it.roundToInt()) },
    ).joinToString(" and ") + " since the codes were cleared, and " + monitorWords(read.monitors)

    private fun monitorWords(tally: MonitorTally?): String =
        tally?.let { "${it.incomplete} of ${it.supported} readiness monitors not complete" } ?: "the readiness monitors not read"

    private fun warmUps(count: Int): String = if (count == 1) "1 warm-up" else "$count warm-ups"

    private fun distance(kilometres: Double, units: Units): String = "${units.distance.fromKilometres(kilometres).roundToInt()} ${units.distance.spoken}"

    private fun Measured.words(name: String, read: (Double) -> String): String = when (this) {
        is Measured.Value -> read(value)
        is Measured.Failed -> "$name not read ($reason)"
    }

    private const val HIDDEN_FAULT =
        "A recent clear can hide a fault that has not set its code again yet, so no codes now does not mean no faults."

    private const val SURVIVES_A_CLEAR =
        "The car keeps a permanent code through a clear until its own test passes, so each one is a fault that survived any clear, even with no stored code."

    private const val COMPARE_DASHBOARD = "Ask the user to compare it with the dashboard."

    private val NOT_CHECKED =
        "- This read did not check whether the codes were cleared recently. Call ${OttoTool.ConnectAdapter.toolName} to read the car again with that check."
}
