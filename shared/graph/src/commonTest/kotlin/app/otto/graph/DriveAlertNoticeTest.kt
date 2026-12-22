package app.otto.graph

import app.otto.garage.DriveAlert
import app.otto.garage.NewCode
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.voice.AlertUnsaid
import kotlin.test.Test
import kotlin.test.assertEquals

class DriveAlertNoticeTest {
    private val posted = mutableListOf<Pair<DriveAlert, AlertUnsaid>>()

    private fun code(code: String, kind: CodeKind) = NewCode(DtcCode.parse(code)!!, kind)

    private fun notice(alert: DriveAlert) = DriveAlertNotice(alert) { shown, why -> posted += shown to why }

    @Test
    fun newCodesJoinedTogetherRepostOnceWithEveryCode() {
        val older = notice(DriveAlert.NewCodes(listOf(code("P0301", CodeKind.Pending), code("P0171", CodeKind.Stored))))
        val newer = notice(DriveAlert.NewCodes(listOf(code("P0301", CodeKind.Stored))))
        older.joined(newer).repost(AlertUnsaid.CallEnded)
        val joined = DriveAlert.NewCodes(listOf(code("P0171", CodeKind.Stored), code("P0301", CodeKind.Stored)))
        assertEquals(listOf<Pair<DriveAlert, AlertUnsaid>>(joined to AlertUnsaid.CallEnded), posted)
    }

    @Test
    fun aNewerAlertOfAnotherKindReplacesTheOlder() {
        notice(DriveAlert.Overheating(116.0)).joined(notice(DriveAlert.Overheating(118.0))).repost(AlertUnsaid.Failed)
        assertEquals(listOf<Pair<DriveAlert, AlertUnsaid>>(DriveAlert.Overheating(118.0) to AlertUnsaid.Failed), posted)
    }
}
