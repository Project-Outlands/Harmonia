package top.outlands.harmonia.testkit;

import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.core.engine.AudioEngines;
import top.outlands.harmonia.core.engine.EngineConfig;
import top.outlands.harmonia.spi.backend.AudioBackend;

import java.io.ByteArrayInputStream;

public final class AudioTestFixtures {
    private AudioTestFixtures() {
    }

    public static AudioEngine newEngine(AudioBackend backend) {
        return AudioEngines.create(new EngineConfig(
                "harmonia-test",
                "test",
                backend,
                key -> new ByteArrayInputStream(new byte[0]),
                64
        ));
    }
}
