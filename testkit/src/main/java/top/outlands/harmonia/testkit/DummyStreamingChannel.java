package top.outlands.harmonia.testkit;

import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.spi.backend.BackendStreamingChannel;

import java.util.ArrayList;
import java.util.List;

public final class DummyStreamingChannel implements BackendStreamingChannel {
    private final AudioChannelId id;
    private final PcmFormat format;
    private final int bufferSize;
    private final int bufferCount;
    private final List<String> operations;
    private int queuedBuffers;
    private int processedBuffers;
    private long totalBytesQueued;
    private boolean playing;
    private boolean everPlayed;
    private boolean closed;
    private float volume = 1.0F;
    private float pitch = 1.0F;
    private AudioPosition position = AudioPosition.ZERO;
    private AudioVelocity velocity = AudioVelocity.ZERO;
    private AttenuationModel attenuation = AttenuationModel.NONE;
    private RolloffModel rolloff = RolloffModel.DEFAULT;
    private boolean looping;
    private boolean relative;

    public DummyStreamingChannel(
            AudioChannelId id,
            PcmFormat format,
            int bufferSize,
            int bufferCount,
            List<String> operations
    ) {
        this.id = id;
        this.format = format;
        this.bufferSize = bufferSize;
        this.bufferCount = bufferCount;
        this.operations = operations;
    }

    public long totalBytesQueued() {
        return totalBytesQueued;
    }

    @Override
    public AudioChannelId id() {
        return id;
    }

    @Override
    public int bufferSize() {
        return bufferSize;
    }

    @Override
    public int bufferCount() {
        return bufferCount;
    }

    @Override
    public int queuedBuffers() {
        return queuedBuffers;
    }

    @Override
    public int queue(byte[] pcmData, int offset, int length) {
        if (closed) {
            return 0;
        }
        if (length <= 0 || length > bufferSize || length % format.bytesPerFrame() != 0) {
            throw new IllegalArgumentException("Invalid streaming PCM chunk size: " + length);
        }
        if (queuedBuffers >= bufferCount) {
            return 0;
        }
        queuedBuffers++;
        totalBytesQueued += length;
        operations.add("queueStream:" + id.value() + ":" + length);
        return length;
    }

    @Override
    public int processedBuffers() {
        int processed = queuedBuffers;
        queuedBuffers = 0;
        processedBuffers += processed;
        return processed;
    }

    @Override
    public long playedBytes() {
        // Matches processedBuffers(): everything that was queued counts as played.
        return totalBytesQueued;
    }

    @Override
    public boolean hasUnderrun() {
        return everPlayed && queuedBuffers == 0;
    }

    @Override
    public void flush() {
        queuedBuffers = 0;
        playing = false;
        operations.add("flushStream:" + id.value());
    }

    @Override
    public void play() {
        playing = true;
        everPlayed = true;
        operations.add("playStream:" + id.value());
    }

    @Override
    public void pause() {
        playing = false;
    }

    @Override
    public void stop() {
        playing = false;
    }

    @Override
    public void rewind() {
        playing = false;
    }

    @Override
    public boolean playing() {
        return playing;
    }

    @Override
    public void setVolume(float volume) {
        this.volume = volume;
    }

    @Override
    public void setPitch(float pitch) {
        this.pitch = pitch;
    }

    @Override
    public void setPosition(AudioPosition position) {
        this.position = position;
    }

    @Override
    public void setVelocity(AudioVelocity velocity) {
        this.velocity = velocity;
    }

    @Override
    public void setAttenuation(AttenuationModel attenuation) {
        this.attenuation = attenuation;
    }

    @Override
    public void setRolloff(RolloffModel rolloff) {
        this.rolloff = rolloff;
    }

    @Override
    public void setLooping(boolean looping) {
        this.looping = looping;
        operations.add("loopingStream:" + id.value() + ":" + looping);
    }

    @Override
    public void setRelative(boolean relative) {
        this.relative = relative;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        playing = false;
        operations.add("closeStream:" + id.value());
    }
}
