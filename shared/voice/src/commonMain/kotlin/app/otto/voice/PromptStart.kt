package app.otto.voice

import app.otto.model.Units

data class PromptStart(val brief: Brief, val tools: List<OttoTool>, val units: Units) {
    companion object {
        fun of(state: BriefState, conversation: List<ModelMessage>) = PromptStart(OttoBrief.compose(state), ToolOffer.of(state, conversation), state.units)

        fun of(request: ModelRequest) = PromptStart(request.brief, if (request.toolUse == ToolUse.Undeclared) emptyList() else request.tools, request.units)
    }
}
