package app.otto.ios

import app.otto.voice.RateAsk
import app.otto.voice.RateQuestion

class RateAskView internal constructor(internal val ask: RateAsk) {
    val asksWhy: Boolean get() = ask.question == RateQuestion.WhatWentWrong
}
