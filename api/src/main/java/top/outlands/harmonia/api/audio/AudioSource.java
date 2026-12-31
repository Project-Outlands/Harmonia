package top.outlands.harmonia.api.audio;

import top.outlands.harmonia.api.playback.PlaybackHandle;

public interface AudioSource {
    PlaybackHandle handle();

    PlaybackState state();

    float volume();

    float pitch();

    AudioPosition position();

    AudioVelocity velocity();

    AttenuationModel attenuation();

    RolloffModel rolloff();

    boolean looping();

    /**
     * How much this source asked to be kept. Anything above zero means it is never replaced to make room for
     * another source.
     */
    default float priority() {
        return 0.0F;
    }

    void setVolume(float volume);

    void setPitch(float pitch);

    void setPosition(AudioPosition position);

    void setVelocity(AudioVelocity velocity);

    void setAttenuation(AttenuationModel attenuation);

    void setRolloff(RolloffModel rolloff);

    void setLooping(boolean looping);

    /**
     * Changes that priority while the source exists, so a source that was started without one can be kept from
     * being replaced, and one that was started with one can give it up. A source that does not override this keeps
     * the priority it was started with.
     */
    default void setPriority(float priority) {
    }

    void seek(long frameIndex);

    void play();

    void pause();

    void stop();
}
