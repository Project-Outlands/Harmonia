package top.outlands.harmonia.testkit;

import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.stream.PcmStream;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

public final class TonePcmStream implements PcmStream {
    private final PcmFormat format;
    private final int frames;
    private final double frequency;
    private int position;
    private boolean open = true;

    public TonePcmStream(PcmFormat format, int frames, double frequency) {
        this.format = Objects.requireNonNull(format, "format");
        if (frames < 0) {
            throw new IllegalArgumentException("frames must be non-negative");
        }
        if (!Double.isFinite(frequency) || frequency <= 0.0D) {
            throw new IllegalArgumentException("frequency must be finite and positive");
        }
        this.frames = frames;
        this.frequency = frequency;
    }

    public static TonePcmStream defaultTone(int frames, double frequency) {
        return new TonePcmStream(
                new PcmFormat(44_100, 1, 16, ByteOrder.LITTLE_ENDIAN, true),
                frames,
                frequency
        );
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
        if (position >= frames) {
            return -1;
        }
        int frameBytes = format.bytesPerFrame();
        int framesToWrite = Math.min(length / frameBytes, frames - position);
        var buffer = ByteBuffer.allocate(framesToWrite * frameBytes)
                .order(format.byteOrder());
        for (int i = 0; i < framesToWrite; i++) {
            double time = (position + i) / (double) format.sampleRate();
            short sample = (short) (Math.sin(2.0D * Math.PI * frequency * time) * 16_000.0D);
            if (format.bitsPerSample() == 8) {
                buffer.put((byte) sample);
            } else if (format.bitsPerSample() == 16) {
                buffer.putShort(sample);
            } else if (format.bitsPerSample() == 32) {
                buffer.putInt(sample << 16);
            } else {
                throw new IllegalStateException("TonePcmStream supports 8, 16, and 32-bit PCM");
            }
        }
        byte[] generated = buffer.array();
        System.arraycopy(generated, 0, target, offset, generated.length);
        position += framesToWrite;
        return generated.length;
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
