package top.outlands.harmonia.api.audio;

import top.outlands.harmonia.api.format.PcmFormat;

import java.util.Arrays;

public record AudioBuffer(AudioBufferId id, PcmFormat format, byte[] data) {
    public AudioBuffer {
        if (id == null) {
            throw new IllegalArgumentException("id must not be null");
        }
        if (format == null) {
            throw new IllegalArgumentException("format must not be null");
        }
        if (data == null) {
            throw new IllegalArgumentException("data must not be null");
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
