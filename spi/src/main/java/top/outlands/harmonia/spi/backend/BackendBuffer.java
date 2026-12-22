package top.outlands.harmonia.spi.backend;

import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.audio.AudioBufferId;

public interface BackendBuffer extends AutoCloseable {
    AudioBufferId id();

    AudioBuffer audioData();

    @Override
    void close();
}
