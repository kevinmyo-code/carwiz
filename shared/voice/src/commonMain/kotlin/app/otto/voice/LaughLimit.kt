package app.otto.voice

internal class LaughLimit {
    private var laughedAt: Int? = null

    fun toneOf(tone: Tone, userTurn: Int, opensAnswer: Boolean): Tone {
        if (tone != Tone.Laughing) return tone
        val tooSoon = laughedAt?.let { userTurn - it < USER_TURNS_PER_LAUGH } ?: false
        if (tooSoon || !opensAnswer) return tone.afterOpening
        laughedAt = userTurn
        return tone
    }

    companion object {
        const val USER_TURNS_PER_LAUGH = 6
    }
}
