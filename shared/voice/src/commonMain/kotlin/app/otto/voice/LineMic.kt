package app.otto.voice

enum class LineMic(val quiet: QuietLimit?) {
    Open(QuietLimit(CallLimits.STILL_THERE_AFTER, CallLimits.HANG_UP_AFTER)),
    Off(QuietLimit(CallLimits.MIC_OFF_STILL_THERE_AFTER, CallLimits.MIC_OFF_HANG_UP_AFTER)),
    OnHold(null),
}
