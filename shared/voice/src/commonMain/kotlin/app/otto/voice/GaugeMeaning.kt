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
    LowForAnIdle("lower than normal for a warm idle"),
    HighForAnIdle("higher than normal for a warm idle"),
    LeanForAnIdle("reads lean for a warm idle"),
    RichForAnIdle("reads rich for a warm idle"),
    IdlesNormally("idling normally"),
    IdlesSlowly("idling slower than normal"),
    FasterThanAnIdle("faster than a normal idle"),
    EngineRunning("running"),
    EngineOff("off"),
    Standing("standing still"),
    Moving("moving"),
}
