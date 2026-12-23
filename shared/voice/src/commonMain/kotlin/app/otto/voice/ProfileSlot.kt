package app.otto.voice

enum class ProfileSlot(val wire: String) {
    HandsOn("hands_on"),
    Tools("tools"),
    AnswerStyle("answer_style"),
    FixPreference("fix_preference"),
    RepairBudget("repair_budget"),
    PreferredShop("preferred_shop"),
    ;

    val choices: List<ProfileChoice> get() = ProfileChoice.entries.filter { it.slot == this }
}
