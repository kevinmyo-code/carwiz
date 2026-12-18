package app.otto.voice

enum class ProfileChoice(val slot: ProfileSlot, val wire: String, val words: String) {
    NewToCars(ProfileSlot.HandsOn, "new_to_cars", "new to working on cars"),
    DoesBasics(ProfileSlot.HandsOn, "does_basics", "does basic jobs like fluids, bulbs and wipers"),
    DoesRepairs(ProfileSlot.HandsOn, "does_repairs", "does their own repairs"),
    Mechanic(ProfileSlot.HandsOn, "mechanic", "works as a mechanic"),
    CodeReaderOnly(ProfileSlot.Tools, "code_reader_only", "has only the code reader"),
    HandTools(ProfileSlot.Tools, "hand_tools", "has basic hand tools"),
    JackAndStands(ProfileSlot.Tools, "jack_and_stands", "has hand tools, a jack and stands"),
    FullGarage(ProfileSlot.Tools, "full_garage", "has a full garage or a lift"),
    Short(ProfileSlot.AnswerStyle, "short", "wants short, plain answers"),
    StepByStep(ProfileSlot.AnswerStyle, "step_by_step", "wants step-by-step instructions"),
    Technical(ProfileSlot.AnswerStyle, "technical", "wants the technical detail"),
    DoItMyself(ProfileSlot.FixPreference, "do_it_myself", "prefers to fix things themselves"),
    Shop(ProfileSlot.FixPreference, "shop", "prefers a shop to do the work"),
    DependsOnCost(ProfileSlot.FixPreference, "depends_on_cost", "decides DIY or shop by cost"),
    ;

    val shown: String get() = words.replaceFirstChar { it.uppercaseChar() }

    companion object {
        fun of(slot: String, wire: String): ProfileChoice? = entries.firstOrNull { it.slot.wire == slot && it.wire == wire }
    }
}
