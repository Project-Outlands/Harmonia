package top.outlands.harmonia.spi.backend;

import top.outlands.harmonia.api.audio.*;

public interface BackendChannel extends AutoCloseable {
    AudioChannelId id();

    void play();

    void pause();

    void stop();

    void rewind();

    boolean playing();

    void setVolume(float volume);

    void setPitch(float pitch);

    void setPosition(AudioPosition position);

    void setVelocity(AudioVelocity velocity);

    void setAttenuation(AttenuationModel attenuation);

    void setRolloff(RolloffModel rolloff);

    void setLooping(boolean looping);

    void setRelative(boolean relative);

    @Override
    void close();
}
