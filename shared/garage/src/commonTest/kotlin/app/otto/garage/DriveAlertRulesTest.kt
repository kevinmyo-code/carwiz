package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DriveAlertRulesTest {
    private val codes = CodeAlerts()
    private val limits = LimitAlerts()
    private val coolant = LiveLimit.CoolantTemperature

    private fun code(text: String) = DtcCode.parse(text)!!

    private fun read(stored: List<String> = emptyList(), pending: List<String> = emptyList()) =
        codes.hear(mapOf(CodeKind.Stored to stored.map(::code), CodeKind.Pending to pending.map(::code)))

    private fun newCodes(vararg found: Pair<String, CodeKind>) = DriveAlert.NewCodes(found.map { (text, kind) -> NewCode(code(text), kind) })

    @Test
    fun theFirstReadOfADriveIsWhatTheCarAlreadyHadAndRaisesNothing() {
        assertNull(read(stored = listOf("P0420"), pending = listOf("P0171")))
    }

    @Test
    fun aNewStoredCodeRaisesOneAlert() {
        read(stored = listOf("P0420"))
        assertEquals(newCodes("P0301" to CodeKind.Stored), read(stored = listOf("P0420", "P0301")))
    }

    @Test
    fun theSameCodeAgainRaisesNothing() {
        read()
        read(stored = listOf("P0301"))
        assertNull(read(stored = listOf("P0301")))
    }

    @Test
    fun aCodeThatClearsAndComesBackInTheSameDriveRaisesNothing() {
        read()
        read(pending = listOf("P0301"))
        read()
        assertNull(read(pending = listOf("P0301")))
    }

    @Test
    fun aNewPendingCodeRaisesAnAlertAndRaisesNothingWhenItIsStored() {
        read()
        assertEquals(newCodes("P0301" to CodeKind.Pending), read(pending = listOf("P0301")))
        assertNull(read(stored = listOf("P0301")))
    }

    @Test
    fun twoNewCodesInOneReadRaiseOneAlert() {
        read()
        assertEquals(
            newCodes("P0301" to CodeKind.Stored, "P0302" to CodeKind.Pending),
            read(stored = listOf("P0301"), pending = listOf("P0302", "P0301")),
        )
    }

    @Test
    fun overheatingRaisesOneAlert() {
        assertNull(limits.hear(coolant, 95.0))
        assertEquals(DriveAlert.TooHigh(coolant, 116.0), limits.hear(coolant, 116.0))
    }

    @Test
    fun stillHotRaisesNothing() {
        limits.hear(coolant, 116.0)
        assertNull(limits.hear(coolant, 118.0))
        assertNull(limits.hear(coolant, 110.0))
        assertNull(limits.hear(coolant, 116.0))
    }

    @Test
    fun coolingBelowTheResetAndThenOverheatingAgainRaisesASecondAlert() {
        limits.hear(coolant, 116.0)
        assertNull(limits.hear(coolant, 104.0))
        assertEquals(DriveAlert.TooHigh(coolant, 115.0), limits.hear(coolant, 115.0))
    }
}
