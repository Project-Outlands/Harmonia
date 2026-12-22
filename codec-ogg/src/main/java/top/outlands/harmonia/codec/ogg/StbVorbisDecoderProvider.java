package top.outlands.harmonia.codec.ogg;

import top.outlands.harmonia.spi.codec.AudioDecoder;
import top.outlands.harmonia.spi.codec.AudioDecoderProvider;
import top.outlands.harmonia.spi.codec.DecoderCapabilities;

import java.util.Set;

public final class StbVorbisDecoderProvider implements AudioDecoderProvider {
    @Override
    public DecoderCapabilities capabilities() {
        return new DecoderCapabilities("STBVorbis", Set.of("ogg", "oga"), false, true);
    }

    @Override
    public AudioDecoder create() {
        return new StbVorbisDecoder();
    }
}
