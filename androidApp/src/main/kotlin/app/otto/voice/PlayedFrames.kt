package app.otto.voice

import android.media.AudioTimestamp
import android.media.AudioTrack

data class PlayedFrames(val frames: Long, val source: PlaybackEndSource)

enum class PlaybackEndSource(val wire: String) {
    Timestamp("timestamp"),
    Head("head"),
    Estimate("estimate"),
    LateLimit("late_limit"),
}

fun AudioTrack.playedFrames(): PlayedFrames {
    val stamp = AudioTimestamp()
    if (getTimestamp(stamp)) return PlayedFrames(stamp.framePosition, PlaybackEndSource.Timestamp)
    return PlayedFrames(playbackHeadPosition.toUInt().toLong(), PlaybackEndSource.Head)
}
