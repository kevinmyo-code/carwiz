package app.otto.voice

enum class GaugeMeaning(val words: String) {
    Normal("normal"),
    WarmingUp("still warming up"),
    NotWarmingUp("below normal and not climbing"),
    BelowNormal("below normal, too soon to say if it is climbing"),
    Cool("cool, with the engine off"),
    AboveNormal("a little hotter than normal"),
    Overheating("dangerously hot"),
    AddingFuel("adding more fuel than normal, so the engine runs lean"),
    CuttingFuel("cutting more fuel than normal, so the engine runs rich"),
    IdlesNormally("idling normally"),
    IdlesSlowly("idling slower than normal"),
    EngineRunning("running"),
    EngineOff("off"),
    Standing("standing still"),
    Moving("moving"),
}
