package top.outlands.harmonia.runtime;

import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.core.engine.AudioEngines;
import top.outlands.harmonia.core.engine.EngineConfig;
import top.outlands.harmonia.legacy.LegacyAudioBridge;
import top.outlands.harmonia.legacy.LegacyBridgeProvider;
import top.outlands.harmonia.openal.OpenALBackend;

import java.io.ByteArrayInputStream;

public final class DefaultLegacyBridgeProvider implements LegacyBridgeProvider {
    @Override
    public LegacyAudioBridge create() {
        AudioEngine engine = AudioEngines.create(new EngineConfig(
                "Harmonia",
                "0.1.0",
                new OpenALBackend(),
                key -> new ByteArrayInputStream(new byte[0]),
                64,
                256,
                64L * 1024L * 1024L,
                65_536,
                4
        ));
        return new DefaultLegacyAudioBridge(engine);
    }
}
