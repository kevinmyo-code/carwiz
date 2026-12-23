package app.otto.voice.demo

import app.otto.voice.AppControl
import app.otto.voice.AppSwitch
import app.otto.voice.OttoVoice
import app.otto.voice.ScreenAnswer
import app.otto.voice.ScreenAsk
import app.otto.voice.SettingChange

object NoAppControl : AppControl {
    override suspend fun onScreen(ask: ScreenAsk): ScreenAnswer = ScreenAnswer.NotOnScreen

    override suspend fun change(change: SettingChange): Unit = error("a call with no app has no settings to change")

    override fun isOn(switch: AppSwitch): Boolean = false

    override fun voice(): OttoVoice = OttoVoice.Standard

    override fun offeredVoices(): List<OttoVoice> = emptyList()

    override fun heldAdapter(): String? = null

    override suspend fun forgetAdapter() = Unit
}
