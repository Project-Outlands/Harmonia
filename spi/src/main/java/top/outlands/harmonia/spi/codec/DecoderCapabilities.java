package top.outlands.harmonia.spi.codec;

import java.util.Set;

public record DecoderCapabilities(String name, Set<String> extensions, boolean streaming, boolean seeking) {
    public DecoderCapabilities {
        extensions = Set.copyOf(extensions);
    }
}
