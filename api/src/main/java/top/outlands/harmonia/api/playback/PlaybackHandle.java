package top.outlands.harmonia.api.playback;

import top.outlands.harmonia.api.audio.AudioChannelId;
import top.outlands.harmonia.api.audio.AudioSourceId;
import top.outlands.harmonia.api.lifecycle.ContextGeneration;

public record PlaybackHandle(
        AudioSourceId sourceId,
        AudioChannelId channelId,
        ContextGeneration generation,
        long sequence
) {
    public PlaybackHandle {
        if (sourceId == null || channelId == null || generation == null) {
            throw new IllegalArgumentException("sourceId, channelId, and generation must not be null");
        }
        if (sequence < 0) {
            throw new IllegalArgumentException("sequence must be non-negative");
        }
    }
}
