package app.otto.voice

import android.media.AudioTimestamp
import android.media.AudioTrack

data class PlayedFrames(val frames: Long, val source: FrameSource)

enum class FrameSource(val end: PlaybackEndSource) {
    Timestamp(PlaybackEndSource.Timestamp),
    Head(PlaybackEndSource.Head),
}

enum class PlaybackEndSource(val wire: String) {
    Timestamp("timestamp"),
    Head("head"),
    Estimate("estimate"),
    LateLimit("late_limit"),
}

fun AudioTrack.playedFrames(): PlayedFrames {
    val stamp = AudioTimestamp()
    if (getTimestamp(stamp)) return PlayedFrames(stamp.framePosition, FrameSource.Timestamp)
    return PlayedFrames(playbackHeadPosition.toUInt().toLong(), FrameSource.Head)
}
