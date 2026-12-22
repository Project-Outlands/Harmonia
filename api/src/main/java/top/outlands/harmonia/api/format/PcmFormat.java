package top.outlands.harmonia.api.format;

import java.nio.ByteOrder;

public record PcmFormat(
        int sampleRate,
        int channels,
        int bitsPerSample,
        ByteOrder byteOrder,
        boolean signed,
        PcmEncoding encoding
) {
    public PcmFormat(int sampleRate, int channels, int bitsPerSample, ByteOrder byteOrder, boolean signed) {
        this(sampleRate, channels, bitsPerSample, byteOrder, signed,
                signed ? PcmEncoding.PCM_SIGNED : PcmEncoding.PCM_UNSIGNED);
    }

    public PcmFormat {
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("sampleRate must be positive");
        }
        if (channels <= 0) {
            throw new IllegalArgumentException("channels must be positive");
        }
        if (bitsPerSample != 8 && bitsPerSample != 16 && bitsPerSample != 24 && bitsPerSample != 32 && bitsPerSample != 64) {
            throw new IllegalArgumentException("unsupported bitsPerSample: " + bitsPerSample);
        }
        if (byteOrder == null) {
            throw new IllegalArgumentException("byteOrder must not be null");
        }
        if (encoding == null) {
            throw new IllegalArgumentException("encoding must not be null");
        }
        if (encoding == PcmEncoding.IEEE_FLOAT && bitsPerSample != 32 && bitsPerSample != 64) {
            throw new IllegalArgumentException("IEEE float requires 32 or 64 bits per sample");
        }
    }

    public int bytesPerSample() {
        return bitsPerSample / 8;
    }

    public int bytesPerFrame() {
        return bytesPerSample() * channels;
    }
}
