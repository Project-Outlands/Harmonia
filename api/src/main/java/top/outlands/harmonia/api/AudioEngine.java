package top.outlands.harmonia.api;

import top.outlands.harmonia.api.AudioEngineInfo;
import top.outlands.harmonia.api.AudioEngineState;
import top.outlands.harmonia.api.audio.AudioSource;
import top.outlands.harmonia.api.audio.AudioTask;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.api.lifecycle.*;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.playback.PlaybackRequest;

import java.util.concurrent.CompletableFuture;

public interface AudioEngine extends AutoCloseable {
    void initialize();

    AudioEngineInfo info();

    AudioEngineState state();

    ContextGeneration contextGeneration();

    PlaybackHandle play(PlaybackRequest request);

    AudioSource source(PlaybackHandle handle);

    void stop(PlaybackHandle handle);

    void pause(PlaybackHandle handle);

    void resume(PlaybackHandle handle);

    PlaybackHandle openRawStream(PcmFormat format, StreamingPolicy streamingPolicy);

    /**
     * Opens a raw stream that asks to be kept: a priority above zero means it is never replaced to make room for
     * another source. An engine that does not override this opens the stream without a priority.
     */
    default PlaybackHandle openRawStream(PcmFormat format, StreamingPolicy streamingPolicy, float priority) {
        return openRawStream(format, streamingPolicy);
    }

    void feedRawAudioData(PlaybackHandle handle, byte[] pcmData);

    void finishRawInput(PlaybackHandle handle);

    void update(long gameTimeNanos);

    void reload(ReloadReason reason);

    void suspend();

    void resumeEngine();

    void setMasterVolume(float volume);

    float getMasterVolume();

    void setListenerPosition(float x, float y, float z);

    void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ);

    void setListenerVelocity(float x, float y, float z);

    <T> CompletableFuture<T> submit(AudioTask<T> task);

    <T> T executeOnAudioThread(AudioTask<T> task);

    void addListener(AudioEngineListener listener);

    void removeListener(AudioEngineListener listener);

    AudioEngineSnapshot snapshot();

    @Override
    void close();
}
