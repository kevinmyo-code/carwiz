package app.otto.voice

enum class ProfileChoice(override val slot: ProfileSlot, val wire: String, override val words: String, override val shown: String) : ProfileAnswer {
    NewToCars(ProfileSlot.HandsOn, "new_to_cars", "new to working on cars", "New to car work"),
    DoesBasics(ProfileSlot.HandsOn, "does_basics", "does basic jobs like fluids, bulbs and wipers", "Basic jobs, like fluids, bulbs and wipers"),
    DoesRepairs(ProfileSlot.HandsOn, "does_repairs", "does their own repairs", "My own repairs"),
    Mechanic(ProfileSlot.HandsOn, "mechanic", "works as a mechanic", "Mechanic by trade"),
    CodeReaderOnly(ProfileSlot.Tools, "code_reader_only", "has only the code reader", "Only the code reader"),
    HandTools(ProfileSlot.Tools, "hand_tools", "has basic hand tools", "Basic hand tools"),
    JackAndStands(ProfileSlot.Tools, "jack_and_stands", "has hand tools, a jack and stands", "Hand tools, a jack and stands"),
    FullGarage(ProfileSlot.Tools, "full_garage", "has a full garage or a lift", "Full garage or a lift"),
    Short(ProfileSlot.AnswerStyle, "short", "wants short, plain answers", "Short and plain"),
    StepByStep(ProfileSlot.AnswerStyle, "step_by_step", "wants step-by-step instructions", "Step by step"),
    Technical(ProfileSlot.AnswerStyle, "technical", "wants the technical detail", "Technical detail"),
    DoItMyself(ProfileSlot.FixPreference, "do_it_myself", "prefers to fix things themselves", "DIY"),
    Shop(ProfileSlot.FixPreference, "shop", "prefers a shop to do the work", "Shop"),
    DependsOnCost(ProfileSlot.FixPreference, "depends_on_cost", "decides DIY or shop by cost", "Depends on cost"),
    ;

    companion object {
        fun of(slot: String, wire: String): ProfileChoice? = entries.firstOrNull { it.slot.wire == slot && it.wire == wire }
    }
}
