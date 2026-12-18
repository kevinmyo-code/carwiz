package app.otto.voice

enum class SpeculationLoss(val wire: String) {
    Changed("changed"),
    Failed("failed"),
    Unused("unused"),
    KeptTalking("kept_talking"),
}
