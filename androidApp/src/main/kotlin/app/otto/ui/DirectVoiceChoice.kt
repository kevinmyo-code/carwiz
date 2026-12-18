package app.otto.ui

import androidx.compose.runtime.Immutable

@Immutable
data class DirectVoiceChoice(val on: Boolean, val onChoose: (Boolean) -> Unit)
