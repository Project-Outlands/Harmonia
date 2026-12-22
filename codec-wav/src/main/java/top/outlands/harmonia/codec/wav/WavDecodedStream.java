package top.outlands.harmonia.codec.wav;

import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.IOException;
import java.util.Objects;

public final class WavDecodedStream implements DecodedStream {
    private final byte[] data;
    private final PcmFormat format;
    private int bytePosition;
    private boolean open = true;

    public WavDecodedStream(byte[] data, PcmFormat format) {
        this.data = data.clone();
        this.format = Objects.requireNonNull(format, "format");
        if (this.data.length % format.bytesPerFrame() != 0) {
            throw new IllegalArgumentException("WAV data does not contain complete PCM frames");
        }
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
        if (bytePosition >= data.length) {
            return -1;
        }
        int count = Math.min(length, data.length - bytePosition);
        System.arraycopy(data, bytePosition, target, offset, count);
        bytePosition += count;
        return count;
    }

    @Override
    public synchronized long lengthFrames() {
        return data.length / format.bytesPerFrame();
    }

    @Override
    public synchronized long positionFrames() {
        return bytePosition / format.bytesPerFrame();
    }

    @Override
    public synchronized void seekFrames(long frameIndex) throws IOException {
        if (frameIndex < 0 || frameIndex > lengthFrames()) {
            throw new IOException("Frame index out of range: " + frameIndex);
        }
        bytePosition = Math.toIntExact(frameIndex * format.bytesPerFrame());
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
