package top.outlands.harmonia.codec;

import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.spi.codec.AudioDecoder;
import top.outlands.harmonia.spi.codec.AudioDecoderProvider;
import top.outlands.harmonia.spi.codec.DecoderCapabilities;

import java.util.Locale;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class DecoderRegistry {
    private final Map<String, AudioDecoder> decoders = new ConcurrentHashMap<>();

    public DecoderRegistry() {
        ServiceLoader.load(AudioDecoderProvider.class).forEach(this::register);
    }

    public DecoderRegistry(Iterable<AudioDecoderProvider> providers) {
        providers.forEach(this::register);
    }

    public void register(AudioDecoderProvider provider) {
        var capabilities = provider.capabilities();
        AudioDecoder decoder = provider.create();
        for (String extension : capabilities.extensions()) {
            register(extension, decoder);
        }
    }

    public void register(String extension, AudioDecoder decoder) {
        var normalized = DecoderCapabilities.normalize(extension);
        decoders.put(normalized, decoder);
    }

    public AudioDecoder find(AudioResourceKey resourceKey) {
        var extension = extension(resourceKey.path());
        var decoder = decoders.get(extension);
        if (decoder == null) {
            throw new AudioException("No audio decoder registered for extension '" + extension + "' (" + resourceKey + ")");
        }
        return decoder;
    }

    public Set<String> extensions() {
        return Set.copyOf(decoders.keySet());
    }

    public static String extension(String path) {
        if (path == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        int dot = path.lastIndexOf('.');
        if (dot <= slash) {
            throw new AudioException("Audio resource has no file extension: " + path);
        }
        return DecoderCapabilities.normalize(path.substring(dot + 1));
    }
}
