package top.outlands.harmonia.legacy;

import top.outlands.harmonia.api.stream.StreamingPolicy;

public record LegacyPlaybackOptions(
        boolean looping,
        float volume,
        float pitch,
        float x,
        float y,
        float z,
        int attenuation,
        float distOrRoll,
        boolean relative,
        StreamingPolicy streamingPolicy
) {
    public LegacyPlaybackOptions {
        if (streamingPolicy == null) {
            throw new IllegalArgumentException("streamingPolicy must not be null");
        }
    }
}
