package app.otto.voice

data class ModelRequest(
    val car: CarSnapshot,
    val adapter: AdapterSeen,
    val knownIssues: String,
    val conversation: List<ModelMessage>,
    val live: LiveBlock,
    val toolsAllowed: Boolean = true,
    val cue: UserCue? = null,
)
