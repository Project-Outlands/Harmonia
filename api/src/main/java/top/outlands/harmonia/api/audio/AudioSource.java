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

    void setVolume(float volume);

    void setPitch(float pitch);

    void setPosition(AudioPosition position);

    void setVelocity(AudioVelocity velocity);

    void setAttenuation(AttenuationModel attenuation);

    void setRolloff(RolloffModel rolloff);

    void setLooping(boolean looping);

    void seek(long frameIndex);

    void play();

    void pause();

    void stop();
}
