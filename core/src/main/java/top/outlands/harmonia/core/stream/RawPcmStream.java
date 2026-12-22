package top.outlands.harmonia.core.stream;

import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.stream.PcmStream;
import top.outlands.harmonia.api.stream.StreamingPolicy;

import java.util.Objects;

public final class RawPcmStream implements PcmStream {
    private final PcmFormat format;
    private final PcmRingBuffer ringBuffer;
    private final StreamingPolicy policy;
    private volatile boolean open = true;

    public RawPcmStream(PcmFormat format, int capacityBytes, StreamingPolicy policy) {
        this.format = Objects.requireNonNull(format, "format");
        this.ringBuffer = new PcmRingBuffer(format, capacityBytes);
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    public int write(byte[] data, int offset, int length) {
        return ringBuffer.write(data, offset, length, policy);
    }

    public void finishInput() {
        ringBuffer.close();
    }

    public PcmRingBuffer ringBuffer() {
        return ringBuffer;
    }

    @Override
    public PcmFormat format() {
        return format;
    }

    @Override
    public int read(byte[] target, int offset, int length) {
        return ringBuffer.read(target, offset, length);
    }

    @Override
    public boolean isOpen() {
        return open && !ringBuffer.isClosed();
    }

    @Override
    public void close() {
        if (open) {
            open = false;
            ringBuffer.close();
        }
    }
}
