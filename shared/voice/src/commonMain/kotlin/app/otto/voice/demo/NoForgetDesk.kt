package app.otto.voice.demo

import app.otto.voice.CallsDeleted
import app.otto.voice.ForgetDesk
import app.otto.voice.Forgetting
import app.otto.voice.Forgotten
import app.otto.voice.MemoryItem
import app.otto.voice.SavedCall
import app.otto.voice.SavedNote
import kotlin.time.Instant

object NoForgetDesk : ForgetDesk {
    override suspend fun notes(): List<SavedNote>? = null

    override suspend fun calls(): List<SavedCall>? = null

    override suspend fun forget(note: MemoryItem): Forgetting = Forgetting.NothingThere

    override suspend fun putBack(note: Forgotten): Boolean = false

    override suspend fun forgetEverything(): Boolean = false

    override suspend fun deleteCall(started: Instant): CallsDeleted = CallsDeleted.NotDeleted

    override suspend fun deleteAllCalls(): CallsDeleted = CallsDeleted.NotDeleted
}
