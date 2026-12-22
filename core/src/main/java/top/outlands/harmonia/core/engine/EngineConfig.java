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
        long maxCachedBytes,
        int streamBufferSize,
        int streamBufferCount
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
        if (streamBufferSize <= 0 || streamBufferSize % 2 != 0) {
            throw new IllegalArgumentException("streamBufferSize must be positive and even");
        }
        if (streamBufferCount <= 0) {
            throw new IllegalArgumentException("streamBufferCount must be positive");
        }
    }
}
