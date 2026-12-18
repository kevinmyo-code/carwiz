package app.otto.ui

import androidx.compose.runtime.Immutable
import app.otto.voice.DirectBrain

@Immutable
data class DirectVoiceChoice(
    val on: Boolean,
    val brain: DirectBrain,
    val onChoose: (Boolean) -> Unit,
    val onChooseBrain: (DirectBrain) -> Unit,
)
