package app.otto.anthropic

import app.otto.voice.ModelAway
import app.otto.voice.ModelLinkRefused

internal object AnthropicAway {
    private val TURNED_DOWN = 400..499

    fun noToken() = ModelAway("no_token", ModelAway.Until.TheCall)

    fun because(failed: Exception): ModelAway = when (failed) {
        is ModelLinkRefused -> ModelAway("status_${failed.status}", if (failed.status in TURNED_DOWN) ModelAway.Until.TheCall else ModelAway.Until.ThisReply, failed, AnthropicAccount.stop(failed))
        is AnthropicFailed -> ModelAway(failed.why, ModelAway.Until.ThisReply, failed)
        else -> ModelAway(AnthropicFailed.BROKEN, ModelAway.Until.ThisReply, failed)
    }
}
