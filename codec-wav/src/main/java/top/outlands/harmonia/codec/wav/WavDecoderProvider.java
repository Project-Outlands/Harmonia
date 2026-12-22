package top.outlands.harmonia.codec.wav;

import top.outlands.harmonia.spi.codec.AudioDecoder;
import top.outlands.harmonia.spi.codec.AudioDecoderProvider;
import top.outlands.harmonia.spi.codec.DecoderCapabilities;

import java.util.Set;

public final class WavDecoderProvider implements AudioDecoderProvider {
    @Override
    public DecoderCapabilities capabilities() {
        return new DecoderCapabilities("Harmonia WAV", Set.of("wav", "wave"), false, true);
    }

    @Override
    public AudioDecoder create() {
        return new WavDecoder();
    }
}
