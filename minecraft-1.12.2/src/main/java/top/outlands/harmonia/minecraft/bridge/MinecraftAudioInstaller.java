package top.outlands.harmonia.minecraft.bridge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import top.outlands.harmonia.minecraft.resource.MinecraftResourceResolver;
import paulscode.sound.SoundSystemConfig;
import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.core.engine.AudioEngines;
import top.outlands.harmonia.core.engine.EngineConfig;
import top.outlands.harmonia.legacy.LegacyAudioBridge;
import top.outlands.harmonia.legacy.LegacyBridges;
import top.outlands.harmonia.openal.OpenALBackend;
import top.outlands.harmonia.runtime.DefaultLegacyAudioBridge;

public final class MinecraftAudioInstaller {
    private MinecraftAudioInstaller() {
    }

    public static LegacyAudioBridge install() {
        return install(Minecraft.func_71410_x());
    }

    public static LegacyAudioBridge install(Minecraft minecraft) {
        IResourceManager resourceManager = minecraft.func_110442_L();
        AudioEngine engine = AudioEngines.create(new EngineConfig(
                "Harmonia Minecraft",
                "0.1.0",
                new OpenALBackend(),
                new MinecraftResourceResolver(resourceManager),
                Math.max(16, SoundSystemConfig.getNumberNormalChannels()
                        + SoundSystemConfig.getNumberStreamingChannels()),
                256,
                64L * 1024L * 1024L,
                SoundSystemConfig.getStreamingBufferSize(),
                SoundSystemConfig.getNumberStreamingBuffers()
        ));
        engine.setMasterVolume(SoundSystemConfig.getMasterGain());
        return install(engine);
    }

    public static LegacyAudioBridge install(AudioEngine engine) {
        LegacyAudioBridge bridge = new DefaultLegacyAudioBridge(engine);
        LegacyBridges.install(bridge);
        return bridge;
    }
}
