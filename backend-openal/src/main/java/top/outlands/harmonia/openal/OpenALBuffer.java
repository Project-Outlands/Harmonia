package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL10;
import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.audio.AudioBufferId;
import top.outlands.harmonia.spi.backend.BackendBuffer;

public final class OpenALBuffer implements BackendBuffer {
    private final int pointer;
    private final AudioBuffer audioData;
    private volatile boolean closed;

    OpenALBuffer(int pointer, AudioBuffer audioData) {
        this.pointer = pointer;
        this.audioData = audioData;
    }

    int pointer() {
        return pointer;
    }

    @Override
    public AudioBufferId id() {
        return audioData.id();
    }

    @Override
    public AudioBuffer audioData() {
        return audioData;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        AL10.alDeleteBuffers(pointer);
        OpenALErrorChecker.checkAl("alDeleteBuffers");
    }
}
