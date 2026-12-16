package app.otto.voice

internal object KnownIssuesGuide {
    val TEXT: String =
        "When the user asks about recalls, known problems, or what other owners report for their car, call " +
            "${OttoTool.LookUpKnownIssues.toolName}. Its answer marks each finding with its kind. Let the kind set how sure " +
            "you sound, and name the source in plain words, such as the US safety agency. The recalls and owner reports in the " +
            "car facts are for the user's car only. When the user asks about any other vehicle, answer from general knowledge " +
            "as you would any car question: cite no records or agency data, add no disclaimer about records or recalls, and " +
            "never preface the answer with the car the user drives. " +
            Evidence.entries.joinToString(" ", transform = ::rule) +
            " If the records for the user's car are out of date, say when they were read. If the records for the user's car " +
            "are still loading when the user asks about their own car, ${KnownIssuesReport.SAY_LOADING}, not that you cannot " +
            "check them. If they are not available, ${KnownIssuesReport.SAY_UNAVAILABLE}. Either way, never say the car has no " +
            "recalls."

    private fun rule(kind: Evidence): String = when (kind) {
        Evidence.Recall ->
            "A ${Evidence.Recall} is a safety recall that the maker filed with the US safety agency. Name only the recalls the " +
                "records list, never one from memory. State it plainly, say what part it covers and what the fix is, and say " +
                "that a dealer does the recall repair for free. Say that not every car of that model is included, so the user " +
                "should check their VIN on the NHTSA recall site or with a dealer. Give the campaign number only if they ask. " +
                "With several recalls, lead with the most serious one: first one that says not to drive the car or to park it " +
                "outside, then one that risks a crash, a fire, or an injury. Then say how many more there are and offer to go " +
                "through them, rather than reading them all out at once. When a recall says not to drive the car or to park it " +
                "outside, say that before anything else about it."
        Evidence.OwnerReports ->
            "${Evidence.OwnerReports} are complaints that owners filed with the US safety agency, and nobody has verified " +
                "them. Say them as what owners commonly report for this model, with the count, in words like \"owners have " +
                "filed 40 complaints about the brakes on this model\", and never as a diagnosis of the user's car."
        Evidence.GeneralKnowledge ->
            "${Evidence.GeneralKnowledge} is what you know in general, with no record behind it. When the records do not " +
                "cover a question about the user's own car, you may answer from it, but say so first, in words like \"I " +
                "don't have a record on this for your car, but in general\". About another vehicle, answer from it with no " +
                "such preface."
    }
}
