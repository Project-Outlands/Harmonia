package top.outlands.harmonia.runtime;

import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.core.engine.AudioEngines;
import top.outlands.harmonia.core.engine.EngineConfig;
import top.outlands.harmonia.legacy.LegacyAudioBridge;
import top.outlands.harmonia.legacy.LegacyBridgeProvider;
import top.outlands.harmonia.openal.OpenALBackend;
import paulscode.sound.SoundSystemConfig;

import java.io.ByteArrayInputStream;

public final class DefaultLegacyBridgeProvider implements LegacyBridgeProvider {
    @Override
    public LegacyAudioBridge create() {
        AudioEngine engine = AudioEngines.create(new EngineConfig(
                "Harmonia",
                "0.1.0",
                new OpenALBackend(),
                key -> new ByteArrayInputStream(new byte[0]),
                Math.max(16, SoundSystemConfig.getNumberNormalChannels() + SoundSystemConfig.getNumberStreamingChannels()),
                256,
                64L * 1024L * 1024L,
                SoundSystemConfig.getStreamingBufferSize(),
                SoundSystemConfig.getNumberStreamingBuffers(),
                SoundSystemConfig.getNumberNormalChannels(),
                SoundSystemConfig.getNumberStreamingChannels()
        ));
        engine.setMasterVolume(SoundSystemConfig.getMasterGain());
        return new DefaultLegacyAudioBridge(engine);
    }
}
