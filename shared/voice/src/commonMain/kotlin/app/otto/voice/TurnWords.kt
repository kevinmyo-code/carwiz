package app.otto.voice

enum class TurnWords {
    None,
    Said,
    ;

    companion object {
        fun of(modelSpoke: Boolean): TurnWords = if (modelSpoke) Said else None
    }
}
