package app.otto.voice

data class CallControls(
    val call: CallState,
    val mode: AudioMode,
    val hold: HoldCause? = null,
    val muted: Boolean = false,
    val voiceMode: AudioMode = AudioMode.Speaker,
    val chatOpen: Boolean = false,
) {
    val heldCause: HoldCause? get() = hold?.takeIf { mode.spoken && !call.over }

    val resumesOnTap: Boolean get() = when (heldCause) {
        HoldCause.Loss, HoldCause.Refused -> true
        HoldCause.LossTransient, null -> false
    }

    val showsMuted: Boolean get() = muted && mode.spoken && !call.over

    val chatShown: Boolean get() = chatOpen || mode == AudioMode.ChatOnly

    val typing: Boolean get() = chatShown || showsMuted

    val focus: Boolean get() = !chatShown

    val face: CallFace get() = when {
        heldCause != null -> CallFace.OnHold
        showsMuted && call == CallState.Listening -> CallFace.Muted
        else -> CallFace.of(call)
    }

    val speakerTap: AudioMode get() = when {
        resumesOnTap -> mode
        mode == AudioMode.Speaker -> AudioMode.Handset
        else -> AudioMode.Speaker
    }

    val chatTap: ChatTap get() = if (mode == AudioMode.ChatOnly) SwitchToVoice(voiceMode) else ShowChat(open = !chatOpen)

    fun chatting(open: Boolean): CallControls = copy(chatOpen = open)
}

enum class CallFace {
    OnHold,
    Muted,
    Ringing,
    Listening,
    Thinking,
    Talking,
    Ended,
    Dropped,
    ;

    companion object {
        fun of(call: CallState): CallFace = when (call) {
            CallState.PickingUp -> Ringing
            CallState.Listening -> Listening
            CallState.Thinking -> Thinking
            CallState.Speaking -> Talking
            CallState.Ended -> Ended
            CallState.Dropped -> Dropped
        }
    }
}

sealed interface ChatTap

data class SwitchToVoice(val mode: AudioMode) : ChatTap

data class ShowChat(val open: Boolean) : ChatTap
