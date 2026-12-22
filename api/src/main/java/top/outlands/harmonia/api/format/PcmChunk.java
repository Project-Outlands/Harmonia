package top.outlands.harmonia.api.format;

import java.util.Arrays;

public record PcmChunk(byte[] data, PcmFormat format) {
    public PcmChunk {
        if (data == null) {
            throw new IllegalArgumentException("data must not be null");
        }
        if (format == null) {
            throw new IllegalArgumentException("format must not be null");
        }
        if (data.length % format.bytesPerFrame() != 0) {
            throw new IllegalArgumentException("data length must contain complete PCM frames");
        }
        data = Arrays.copyOf(data, data.length);
    }

    @Override
    public byte[] data() {
        return Arrays.copyOf(data, data.length);
    }
}
