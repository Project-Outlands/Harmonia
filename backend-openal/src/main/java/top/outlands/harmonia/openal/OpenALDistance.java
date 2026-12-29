package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL10;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.audio.RolloffModel;

/**
 * Distance attenuation for one source, computed here and applied through {@code AL_GAIN}.
 *
 * <p>OpenAL's own distance model is deliberately not used:
 * <ul>
 *   <li>{@code alDistanceModel} is context-wide, so every source that set its model changed it for every other
 *       source - one music or UI sound was enough to switch attenuation off for the positioned ones. This build of
 *       OpenAL Soft also ignores a per-source {@code AL_DISTANCE_MODEL}, so there is no way to isolate them.</li>
 *   <li>The linear model fades towards {@code AL_MAX_DISTANCE}, which is unbounded by default, so a linear source
 *       never got quieter in the first place.</li>
 * </ul>
 * The context is created with {@code AL_NONE} and the gain is computed per source instead, the way Paulscode's
 * linear attenuation did it ({@code 1 - distance / fade distance}).
 */
final class OpenALDistance {
    /** Reference distance of the rolloff models: OpenAL's default for a source. */
    private static final float REFERENCE_DISTANCE = 1.0F;

    private OpenALDistance() {
    }

    static void applyGain(
            int source,
            float volume,
            AudioPosition listener,
            AudioPosition sourcePosition,
            AttenuationModel attenuation,
            RolloffModel rolloff,
            boolean relative
    ) {
        float distance = relative ? 0.0F : distance(listener, sourcePosition);
        AL10.alSourcef(source, AL10.AL_GAIN, volume * gain(attenuation, rolloff, distance));
        OpenALErrorChecker.checkAl("alSourcef(AL_GAIN)");
    }

    static float gain(AttenuationModel attenuation, RolloffModel rolloff, float distance) {
        return switch (attenuation) {
            case NONE -> 1.0F;
            case LINEAR -> {
                float fadeDistance = rolloff.factor();
                if (distance <= 0.0F) {
                    yield 1.0F;
                }
                if (distance >= fadeDistance) {
                    yield 0.0F;
                }
                yield 1.0F - distance / fadeDistance;
            }
            case INVERSE -> 1.0F / (1.0F
                    + rolloff.factor() * (Math.max(distance, REFERENCE_DISTANCE) - REFERENCE_DISTANCE));
            case EXPONENTIAL -> (float) Math.pow(
                    Math.max(distance, REFERENCE_DISTANCE) / REFERENCE_DISTANCE, -rolloff.factor());
        };
    }

    static float distance(AudioPosition listener, AudioPosition source) {
        float dx = source.x() - listener.x();
        float dy = source.y() - listener.y();
        float dz = source.z() - listener.z();
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
