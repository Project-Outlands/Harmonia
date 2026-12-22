package top.outlands.harmonia.spi.codec;

@FunctionalInterface
public interface AudioDecoderProvider {
    AudioDecoder create();
}
