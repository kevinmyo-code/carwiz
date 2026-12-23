package app.otto.anthropic

class AnthropicFailed(what: String, val why: String = BROKEN) : Exception(what) {
    companion object {
        const val BROKEN = "broken"
    }
}
