package app.otto.voice

import kotlinx.datetime.TimeZone

data class ModelRequest(
    val car: CarSnapshot,
    val adapter: AdapterSeen,
    val knownIssues: String,
    val conversation: List<ModelMessage>,
    val live: LiveBlock,
    val zone: TimeZone,
    val toolsAllowed: Boolean = true,
    val cue: UserCue? = null,
)
