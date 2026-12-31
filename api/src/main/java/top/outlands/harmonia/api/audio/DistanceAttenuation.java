package top.outlands.harmonia.api.audio;

/**
 * Distance attenuation as a number, independent of any backend.
 *
 * <p>The OpenAL backend applies it through the source gain rather than through OpenAL's own distance model, whose
 * setting is context-wide and would be reset by every source that set it. The engine uses the same numbers to
 * decide which source matters least when a channel pool is full, so what the engine considers audible is what the
 * backend actually plays.
 *
 * <p>The linear curve is the one Paulscode's linear attenuation produced: full volume at the source, fading to
 * silence at the fade distance ({@link RolloffModel#factor()}). The rolloff curves are OpenAL's inverse and
 * exponential models with the default reference distance of one unit.
 */
public final class DistanceAttenuation {
    private static final float REFERENCE_DISTANCE = 1.0F;

    private DistanceAttenuation() {
    }

    public static float gain(AttenuationModel attenuation, RolloffModel rolloff, float distance) {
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

    public static float distance(AudioPosition listener, AudioPosition source) {
        float dx = source.x() - listener.x();
        float dy = source.y() - listener.y();
        float dz = source.z() - listener.z();
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
