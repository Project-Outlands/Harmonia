package top.outlands.harmonia.testkit;

import top.outlands.harmonia.api.format.PcmFormat;

import java.nio.ByteOrder;
import java.util.Arrays;

public final class SilencePcmStream implements top.outlands.harmonia.api.stream.PcmStream {
    private final byte[] data;
    private final PcmFormat format;
    private int position;
    private boolean open = true;

    public SilencePcmStream(PcmFormat format, int frames) {
        this.format = format;
        this.data = new byte[Math.multiplyExact(frames, format.bytesPerFrame())];
    }

    @Override
    public PcmFormat format() {
        return format;
    }

    @Override
    public synchronized int read(byte[] target, int offset, int length) {
        if (!open) {
            return -1;
        }
        if (position >= data.length) {
            return -1;
        }
        int count = Math.min(length, data.length - position);
        System.arraycopy(data, position, target, offset, count);
        position += count;
        return count;
    }

    @Override
    public synchronized boolean isOpen() {
        return open;
    }

    @Override
    public synchronized void close() {
        open = false;
    }

    public static SilencePcmStream defaultSilence(int frames) {
        return new SilencePcmStream(
                new PcmFormat(44_100, 1, 16, ByteOrder.LITTLE_ENDIAN, true),
                frames
        );
    }
}
