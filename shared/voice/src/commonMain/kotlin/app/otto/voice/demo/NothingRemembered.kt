package app.otto.voice.demo

import app.otto.voice.Memory
import app.otto.voice.Recall

object NothingRemembered : Memory {
    override suspend fun recall() = Recall.Off
}
