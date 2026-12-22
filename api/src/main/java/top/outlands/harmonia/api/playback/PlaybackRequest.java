package top.outlands.harmonia.api.playback;

import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.stream.PcmStream;
import top.outlands.harmonia.api.stream.StreamingPolicy;

import java.util.Objects;

public record PlaybackRequest(
        AudioResourceKey resourceKey,
        PcmStream stream,
        boolean looping,
        float volume,
        float pitch,
        AudioPosition position,
        AudioVelocity velocity,
        AttenuationModel attenuation,
        RolloffModel rolloff,
        float priority,
        String category,
        boolean relativeToListener,
        StreamingPolicy streamingPolicy
) {
    public PlaybackRequest {
        if ((resourceKey == null) == (stream == null)) {
            throw new IllegalArgumentException("exactly one of resourceKey or stream must be set");
        }
        if (!Float.isFinite(volume) || volume < 0.0F) {
            throw new IllegalArgumentException("volume must be finite and non-negative");
        }
        if (!Float.isFinite(pitch) || pitch <= 0.0F) {
            throw new IllegalArgumentException("pitch must be finite and positive");
        }
        if (position == null || velocity == null) {
            throw new IllegalArgumentException("position and velocity must not be null");
        }
        if (attenuation == null || rolloff == null) {
            throw new IllegalArgumentException("attenuation and rolloff must not be null");
        }
        if (!Float.isFinite(priority)) {
            throw new IllegalArgumentException("priority must be finite");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("category must not be blank");
        }
        if (streamingPolicy == null) {
            throw new IllegalArgumentException("streamingPolicy must not be null");
        }
    }

    public static PlaybackRequest pcm(PcmStream stream) {
        return new PlaybackRequest(
                null,
                Objects.requireNonNull(stream, "stream"),
                false,
                1.0F,
                1.0F,
                AudioPosition.ZERO,
                AudioVelocity.ZERO,
                AttenuationModel.NONE,
                RolloffModel.DEFAULT,
                0.0F,
                "master",
                false,
                StreamingPolicy.DROP_OLDEST
        );
    }

    public static PlaybackRequest resource(AudioResourceKey resourceKey) {
        return new PlaybackRequest(
                Objects.requireNonNull(resourceKey, "resourceKey"),
                null,
                false,
                1.0F,
                1.0F,
                AudioPosition.ZERO,
                AudioVelocity.ZERO,
                AttenuationModel.NONE,
                RolloffModel.DEFAULT,
                0.0F,
                "master",
                false,
                StreamingPolicy.DROP_OLDEST
        );
    }
}
