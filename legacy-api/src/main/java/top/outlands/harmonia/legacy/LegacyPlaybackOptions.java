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
        StreamingPolicy streamingPolicy,
        boolean priority
) {
    /**
     * Without a priority: a source that did not ask to be kept, so another source may replace it when the channel
     * pools are full. Kept so that code compiled against the ten-argument constructor keeps linking.
     */
    public LegacyPlaybackOptions(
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
        this(looping, volume, pitch, x, y, z, attenuation, distOrRoll, relative, streamingPolicy, false);
    }

    public LegacyPlaybackOptions {
        if (streamingPolicy == null) {
            throw new IllegalArgumentException("streamingPolicy must not be null");
        }
    }
}
