package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class PastCallsNoticeTest {
    @Test
    fun aFailureStaysLongerThanASave() {
        PastCallsNotice.entries.filter { it != PastCallsNotice.Saved }.forEach {
            assertTrue(it.shownFor >= 4.seconds, "$it shows for ${it.shownFor}")
            assertTrue(it.shownFor > PastCallsNotice.Saved.shownFor)
        }
    }
}
