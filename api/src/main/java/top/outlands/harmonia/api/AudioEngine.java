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

    void feedRawAudioData(PlaybackHandle handle, byte[] pcmData);

    void finishRawInput(PlaybackHandle handle);

    void update(long gameTimeNanos);

    void reload(ReloadReason reason);

    void suspend();

    void resumeEngine();

    <T> CompletableFuture<T> submit(AudioTask<T> task);

    <T> T executeOnAudioThread(AudioTask<T> task);

    void addListener(AudioEngineListener listener);

    void removeListener(AudioEngineListener listener);

    AudioEngineSnapshot snapshot();

    @Override
    void close();
}
