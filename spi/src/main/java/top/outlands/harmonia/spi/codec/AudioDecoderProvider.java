package top.outlands.harmonia.spi.codec;

public interface AudioDecoderProvider {
    DecoderCapabilities capabilities();

    AudioDecoder create();
}
