package app.otto.voice

internal data class ToolBack(val tool: String, val asked: String?, val car: String?, val came: ToolCame)

internal sealed interface ToolCame {
    data class Answer(val result: String) : ToolCame

    data object Failed : ToolCame
}
