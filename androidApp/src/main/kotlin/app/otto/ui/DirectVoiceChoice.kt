package app.otto.ui

import androidx.compose.runtime.Immutable
import app.otto.voice.DirectStack

@Immutable
data class DirectVoiceChoice(
    val on: Boolean,
    val stack: DirectStack,
    val onChoose: (Boolean) -> Unit,
    val onChooseStack: (DirectStack) -> Unit,
)
