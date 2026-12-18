package app.otto.voice

import app.otto.model.Units

data class ModelRequest(
    val car: CarSnapshot,
    val brief: Brief,
    val facts: String,
    val units: Units,
    val conversation: List<ModelMessage>,
    val live: LiveBlock,
    val tools: List<OttoTool>,
    val toolsAllowed: Boolean = true,
    val cue: UserCue? = null,
)
