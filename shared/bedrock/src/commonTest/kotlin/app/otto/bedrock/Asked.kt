package app.otto.bedrock

import app.otto.model.Units
import app.otto.voice.Brief
import app.otto.voice.CarSnapshot
import app.otto.voice.LiveBlock
import app.otto.voice.LiveState
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.OttoTool
import app.otto.voice.ToolUse
import app.otto.voice.UserCue

const val BRIEF = "You are Otto, a mechanic."
const val FACTS = "Car: GTI. Codes: P0420."
const val LIVE = "Live values: none."

fun asked(conversation: List<ModelMessage>, toolUse: ToolUse = ToolUse.Allowed, cue: UserCue? = null, tools: List<OttoTool> = OttoTool.entries): ModelRequest = ModelRequest(
    CarSnapshot.NoCar,
    Brief(BRIEF, emptyList()),
    FACTS,
    Units.UsCustomary,
    conversation,
    LiveBlock(LIVE, null, LiveState.NoAdapter),
    tools,
    toolUse,
    cue,
)
