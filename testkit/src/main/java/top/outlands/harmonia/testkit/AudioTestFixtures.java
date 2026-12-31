package top.outlands.harmonia.testkit;

import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.resource.AudioResourceResolver;
import top.outlands.harmonia.core.engine.AudioEngines;
import top.outlands.harmonia.core.engine.EngineConfig;
import top.outlands.harmonia.spi.backend.AudioBackend;

import java.io.ByteArrayInputStream;

public final class AudioTestFixtures {
    /** Paulscode's defaults, so tests see the same channel pressure a modded game would. */
    public static final int DEFAULT_MAX_STATIC_CHANNELS = 28;
    public static final int DEFAULT_MAX_STREAMING_CHANNELS = 4;

    private AudioTestFixtures() {
    }

    public static AudioEngine newEngine(AudioBackend backend) {
        return newEngine(backend, key -> new ByteArrayInputStream(new byte[0]));
    }

    public static AudioEngine newEngine(AudioBackend backend, AudioResourceResolver resolver) {
        return newEngine(backend, resolver, 64);
    }

    public static AudioEngine newEngine(AudioBackend backend, AudioResourceResolver resolver, int commandQueueCapacity) {
        return newEngine(
                backend,
                resolver,
                commandQueueCapacity,
                DEFAULT_MAX_STATIC_CHANNELS,
                DEFAULT_MAX_STREAMING_CHANNELS
        );
    }

    public static AudioEngine newEngine(
            AudioBackend backend,
            AudioResourceResolver resolver,
            int commandQueueCapacity,
            int maxStaticChannels,
            int maxStreamingChannels
    ) {
        return AudioEngines.create(new EngineConfig(
                "harmonia-test",
                "test",
                backend,
                resolver,
                commandQueueCapacity,
                256,
                64L * 1024L * 1024L,
                65_536,
                4,
                maxStaticChannels,
                maxStreamingChannels
        ));
    }
}
