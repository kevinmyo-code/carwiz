package app.otto.ios

import app.otto.voice.AudioMode
import app.otto.voice.VoiceLog
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionAllowBluetooth
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionModeVoiceChat

internal fun setCategoryBeforeCall(mode: AudioMode, log: VoiceLog) {
    if (!mode.spoken) return
    try {
        setCallAudioCategory()
    } catch (e: IllegalStateException) {
        log.write("call audio category not set before the call: ${e.message}")
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun setCallAudioCategory() = tried("setting the call audio category") {
    AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayAndRecord, mode = AVAudioSessionModeVoiceChat, options = AVAudioSessionCategoryOptionAllowBluetooth, error = it)
}
