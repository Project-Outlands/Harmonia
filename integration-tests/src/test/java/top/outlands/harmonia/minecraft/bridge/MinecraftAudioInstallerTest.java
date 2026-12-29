package top.outlands.harmonia.minecraft.bridge;

import net.minecraft.client.resources.IResourceManager;
import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.core.engine.EngineConfig;
import top.outlands.harmonia.legacy.LegacyAudioBridge;
import top.outlands.harmonia.legacy.LegacyBridges;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.DummyAudioBackend;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftAudioInstallerTest {
    @Test
    void installsExplicitBridgeForNoArgSoundSystem() {
        AudioEngine engine = AudioTestFixtures.newEngine(new DummyAudioBackend());
        LegacyAudioBridge bridge = MinecraftAudioInstaller.install(engine);
        try {
            assertSame(bridge, LegacyBridges.getInstalled());
            assertSame(engine, bridge.engine());
        } finally {
            LegacyBridges.clear();
            engine.close();
        }
    }

    /**
     * The command queue depth is not a channel count: it has to be deep enough for the bursts the legacy
     * compatibility ticker produces, because commands the queue cannot take are dropped.
     */
    @Test
    void engineConfigSizesTheCommandQueueForLegacyBursts() {
        IResourceManager resourceManager = (IResourceManager) Proxy.newProxyInstance(
                IResourceManager.class.getClassLoader(),
                new Class<?>[]{IResourceManager.class},
                (proxy, method, args) -> null
        );

        EngineConfig config = MinecraftAudioInstaller.engineConfig(resourceManager);

        assertEquals(MinecraftAudioInstaller.COMMAND_QUEUE_CAPACITY, config.commandQueueCapacity());
        assertTrue(config.commandQueueCapacity() >= 256);
    }
}
