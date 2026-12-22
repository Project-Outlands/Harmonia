package top.outlands.harmonia.core.engine;

import top.outlands.harmonia.api.resource.AudioResourceResolver;
import top.outlands.harmonia.spi.backend.AudioBackend;

import java.util.Objects;

public record EngineConfig(
        String name,
        String version,
        AudioBackend backend,
        AudioResourceResolver resourceResolver,
        int commandQueueCapacity,
        int maxCachedBuffers,
        long maxCachedBytes
) {
    public EngineConfig {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("version must not be blank");
        }
        Objects.requireNonNull(backend, "backend");
        Objects.requireNonNull(resourceResolver, "resourceResolver");
        if (commandQueueCapacity <= 0) {
            throw new IllegalArgumentException("commandQueueCapacity must be positive");
        }
        if (maxCachedBuffers <= 0) {
            throw new IllegalArgumentException("maxCachedBuffers must be positive");
        }
        if (maxCachedBytes <= 0) {
            throw new IllegalArgumentException("maxCachedBytes must be positive");
        }
    }
}
