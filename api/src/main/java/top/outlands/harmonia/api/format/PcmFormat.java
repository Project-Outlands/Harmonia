package top.outlands.harmonia.api.format;

import java.nio.ByteOrder;

public record PcmFormat(
        int sampleRate,
        int channels,
        int bitsPerSample,
        ByteOrder byteOrder,
        boolean signed
) {
    public PcmFormat {
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("sampleRate must be positive");
        }
        if (channels <= 0) {
            throw new IllegalArgumentException("channels must be positive");
        }
        if (bitsPerSample != 8 && bitsPerSample != 16 && bitsPerSample != 24 && bitsPerSample != 32) {
            throw new IllegalArgumentException("bitsPerSample must be 8, 16, 24, or 32");
        }
        if (byteOrder == null) {
            throw new IllegalArgumentException("byteOrder must not be null");
        }
    }

    public int bytesPerSample() {
        return bitsPerSample / 8;
    }

    public int bytesPerFrame() {
        return bytesPerSample() * channels;
    }
}
