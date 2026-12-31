package top.outlands.harmonia.minecraft.bridge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import top.outlands.harmonia.minecraft.resource.MinecraftResourceResolver;
import top.outlands.harmonia.minecraft.util.MinecraftReflection;
import paulscode.sound.SoundSystemConfig;
import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.core.engine.AudioEngines;
import top.outlands.harmonia.core.engine.EngineConfig;
import top.outlands.harmonia.legacy.LegacyAudioBridge;
import top.outlands.harmonia.legacy.LegacyBridges;
import top.outlands.harmonia.openal.OpenALBackend;
import top.outlands.harmonia.runtime.DefaultLegacyAudioBridge;

public final class MinecraftAudioInstaller {
    /**
     * Depth of the engine's command queue. The engine has no channel limit, so this is not derived from the
     * Paulscode channel counts: it has to absorb the bursts the legacy compatibility ticker produces (up to seven
     * fire-and-forget commands per source every 50 ms) plus the per-tick listener, update and play commands.
     * Commands the queue cannot take are dropped, so the depth is sized well above a busy scene.
     */
    static final int COMMAND_QUEUE_CAPACITY = 1_024;

    private MinecraftAudioInstaller() {
    }

    public static LegacyAudioBridge install() {
        Minecraft minecraft = MinecraftReflection.invokeStatic(
                Minecraft.class,
                "func_71410_x",
                "getMinecraft",
                new Class<?>[0]
        );
        return install(minecraft);
    }

    public static LegacyAudioBridge install(Minecraft minecraft) {
        IResourceManager resourceManager = MinecraftReflection.invoke(
                minecraft,
                Minecraft.class,
                "func_110442_L",
                "getResourceManager",
                new Class<?>[0]
        );
        AudioEngine engine = AudioEngines.create(engineConfig(resourceManager));
        try {
            engine.setMasterVolume(SoundSystemConfig.getMasterGain());
            return install(engine);
        } catch (RuntimeException | Error e) {
            // An engine nobody ends up holding still owns an audio thread, so it has to be closed here.
            engine.close();
            throw e;
        }
    }

    static EngineConfig engineConfig(IResourceManager resourceManager) {
        return new EngineConfig(
                "Harmonia Minecraft",
                "0.1.0",
                new OpenALBackend(),
                new MinecraftResourceResolver(resourceManager),
                COMMAND_QUEUE_CAPACITY,
                256,
                64L * 1024L * 1024L,
                SoundSystemConfig.getStreamingBufferSize(),
                SoundSystemConfig.getNumberStreamingBuffers(),
                SoundSystemConfig.getNumberNormalChannels(),
                SoundSystemConfig.getNumberStreamingChannels()
        );
    }

    public static LegacyAudioBridge install(AudioEngine engine) {
        LegacyAudioBridge bridge = new DefaultLegacyAudioBridge(engine);
        LegacyBridges.install(bridge);
        return bridge;
    }
}
