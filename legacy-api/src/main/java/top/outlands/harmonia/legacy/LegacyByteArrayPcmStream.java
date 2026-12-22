package top.outlands.harmonia.legacy;

import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.stream.PcmStream;

import java.util.Arrays;

public final class LegacyByteArrayPcmStream implements PcmStream {
    private final byte[] data;
    private final PcmFormat format;
    private int position;
    private boolean open = true;

    public LegacyByteArrayPcmStream(byte[] data, PcmFormat format) {
        this.data = data.clone();
        this.format = format;
    }

    @Override
    public PcmFormat format() {
        return format;
    }

    @Override
    public synchronized int read(byte[] target, int offset, int length) {
        if (!open || position >= data.length) {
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
}
