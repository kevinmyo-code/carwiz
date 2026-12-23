package app.otto.voicetest

import app.otto.voice.LiveBlock
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import kotlin.time.TimeSource

val noLiveData: LiveBlock = LiveBlock.of(LiveWindow(TimeSource.Monotonic.markNow(), LiveState.NoAdapter, emptyList()), said = null, before = emptyList())
