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
    val toolUse: ToolUse = ToolUse.Allowed,
    val cue: UserCue? = null,
    val hardCase: HardCase? = null,
    val mustCall: OttoTool? = null,
) {
    val toolsAllowed: Boolean get() = toolUse == ToolUse.Allowed
}

enum class ToolUse { Allowed, Withheld, Undeclared }
