package top.outlands.harmonia.legacy;

import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.audio.AudioSource;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.stream.PcmStream;
import paulscode.sound.FilenameURL;

public interface LegacyAudioBridge {
    void initialize();

    boolean isInitialized();

    AudioEngine engine();

    AudioSource engineSource(PlaybackHandle handle);

    AudioBuffer loadStatic(FilenameURL filename) throws Exception;

    PcmStream openStreaming(FilenameURL filename) throws Exception;

    PlaybackHandle playStatic(AudioBuffer buffer, LegacyPlaybackOptions options);

    PlaybackHandle playStreaming(PcmStream stream, LegacyPlaybackOptions options);

    PlaybackHandle openRawStream(PcmFormat format, LegacyPlaybackOptions options);

    void stop(PlaybackHandle handle);

    void pause(PlaybackHandle handle);

    void resume(PlaybackHandle handle);

    void setVolume(PlaybackHandle handle, float volume);

    float getVolume(PlaybackHandle handle);

    void setPitch(PlaybackHandle handle, float pitch);

    float getPitch(PlaybackHandle handle);

    void setPosition(PlaybackHandle handle, float x, float y, float z);

    void setVelocity(PlaybackHandle handle, float x, float y, float z);

    void setAttenuation(PlaybackHandle handle, int model);

    void setDistOrRoll(PlaybackHandle handle, float value);

    void setLooping(PlaybackHandle handle, boolean looping);

    /**
     * Whether the source asks to be kept: a source with priority is never replaced to make room for another one. A
     * bridge that does not override this leaves the priority the source was started with in place.
     */
    default void setPriority(PlaybackHandle handle, boolean priority) {
    }

    void feedRawAudioData(PlaybackHandle handle, byte[] data);

    void finishRawInput(PlaybackHandle handle);

    void setMasterVolume(float volume);

    float getMasterVolume();

    void setListenerPosition(float x, float y, float z);

    void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ);

    void setListenerVelocity(float x, float y, float z);

    void changeDopplerFactor(float factor);

    void changeDopplerVelocity(float velocity);

    void update();

    void close();
}
