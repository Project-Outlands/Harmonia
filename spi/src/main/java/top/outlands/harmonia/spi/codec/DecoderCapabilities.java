package top.outlands.harmonia.spi.codec;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public record DecoderCapabilities(String name, Set<String> extensions, boolean streaming, boolean seeking) {
    public DecoderCapabilities {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        var normalized = new TreeSet<String>();
        for (String extension : extensions) {
            if (extension == null || extension.isBlank()) {
                throw new IllegalArgumentException("extensions must not contain blank values");
            }
            normalized.add(normalize(extension));
        }
        extensions = Set.copyOf(normalized);
    }

    public static String normalize(String extension) {
        if (extension == null) {
            throw new IllegalArgumentException("extension must not be null");
        }
        var normalized = extension.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith(".")) {
            normalized = normalized.substring(1);
        }
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("extension must not be blank");
        }
        return normalized;
    }
}
