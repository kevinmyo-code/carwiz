package app.otto.voice

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic

fun voiceLog(log: DebugLog) = VoiceLog { log.write(LogTopic.Voice, it) }
