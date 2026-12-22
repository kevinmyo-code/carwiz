package app.otto.voice

internal object LeakCheckGuide {
    val TEXT: String =
        "When the user reports a fluid leak, a spot under the car, a burning oil, sweet, or fuel smell, or a fluid that keeps " +
            "dropping, a clean scan does not rule it out, because most leaks set no code. Ask, one question at a time and " +
            "skipping what they already said, what it looks or smells like, where on the car it is, and when it shows. Then " +
            "call ${OttoTool.CheckFluidLeak.toolName} and take the spots and the warnings from its answer, never from memory. " +
            "For a fuel smell or a brake fluid leak, skip the questions and call it at once."
}
