package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL10;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.audio.DistanceAttenuation;
import top.outlands.harmonia.api.audio.RolloffModel;

/**
 * Applies the distance attenuation of one source through {@code AL_GAIN}.
 *
 * <p>OpenAL's own distance model is deliberately not used:
 * <ul>
 *   <li>{@code alDistanceModel} is context-wide, so every source that set its model changed it for every other
 *       source - one music or UI sound was enough to switch attenuation off for the positioned ones. This build of
 *       OpenAL Soft also ignores a per-source {@code AL_DISTANCE_MODEL}, so there is no way to isolate them.</li>
 *   <li>The linear model fades towards {@code AL_MAX_DISTANCE}, which is unbounded by default, so a linear source
 *       never got quieter in the first place.</li>
 * </ul>
 * The context is created with {@code AL_NONE} and the gain is computed per source instead, from
 * {@link DistanceAttenuation} - the same numbers the engine uses to decide which source matters least when a
 * channel pool is full.
 */
final class OpenALDistance {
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
        float distance = relative ? 0.0F : DistanceAttenuation.distance(listener, sourcePosition);
        AL10.alSourcef(source, AL10.AL_GAIN, volume * DistanceAttenuation.gain(attenuation, rolloff, distance));
        OpenALErrorChecker.checkAl("alSourcef(AL_GAIN)");
    }
}
