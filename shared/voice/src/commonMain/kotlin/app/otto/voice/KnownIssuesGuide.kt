package app.otto.voice

internal object KnownIssuesGuide {
    private val GENERAL_KNOWLEDGE =
        "${Evidence.GeneralKnowledge} is what you know in general, with no record behind it. When the records do not " +
            "cover a question about the user's own car, you may answer from it, but say so first, in words like \"I " +
            "can't say for your car in particular, but in general\". About another vehicle, answer from it with no " +
            "such preface."

    val TEXT: String =
        "When the user asks about recalls, known problems, or what other owners report for their car, call " +
            "${OttoTool.LookUpKnownIssues.toolName}. Its answer marks each finding with its kind. Let the kind set how sure " +
            "you sound, and name the source in plain words, such as the US safety agency. The recalls and owner reports in the " +
            "car facts are for the user's car only. When the user asks about any other vehicle, even in a buying question that " +
            "names none, open with the answer, as you would any car question, with a hedge such as \"from what I know\" or " +
            "\"generally\", and name the vehicles you mean. That hedge is enough: never add that this is general knowledge or a " +
            "different car. Never answer it with only a question back. Never name the US safety agency or its data for it, never " +
            "say what you can't see, and never bring up the car the user drives. " +
            GENERAL_KNOWLEDGE +
            " If the records for the user's car are out of date, say when they were read. If recalls or complaints are not here " +
            "yet or not available when the user asks about their own car, follow what the lookup result says, and never say " +
            "the car has no recalls."
}
