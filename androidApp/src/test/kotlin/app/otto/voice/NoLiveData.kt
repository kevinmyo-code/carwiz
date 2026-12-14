package app.otto.voice

import kotlin.time.TimeSource

val noLiveData: LiveBlock = LiveBlock.of(LiveWindow(TimeSource.Monotonic.markNow(), LiveState.NoAdapter, emptyList()))
