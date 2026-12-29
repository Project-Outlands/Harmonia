package top.outlands.harmonia.testkit;

import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.resource.AudioResourceResolver;
import top.outlands.harmonia.core.engine.AudioEngines;
import top.outlands.harmonia.core.engine.EngineConfig;
import top.outlands.harmonia.spi.backend.AudioBackend;

import java.io.ByteArrayInputStream;

public final class AudioTestFixtures {
    private AudioTestFixtures() {
    }

    public static AudioEngine newEngine(AudioBackend backend) {
        return newEngine(backend, key -> new ByteArrayInputStream(new byte[0]));
    }

    public static AudioEngine newEngine(AudioBackend backend, AudioResourceResolver resolver) {
        return newEngine(backend, resolver, 64);
    }

    public static AudioEngine newEngine(AudioBackend backend, AudioResourceResolver resolver, int commandQueueCapacity) {
        return AudioEngines.create(new EngineConfig(
                "harmonia-test",
                "test",
                backend,
                resolver,
                commandQueueCapacity,
                256,
                64L * 1024L * 1024L,
                65_536,
                4
        ));
    }
}
