package top.outlands.harmonia.minecraft.bridge;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.legacy.LegacyAudioBridge;
import top.outlands.harmonia.legacy.LegacyBridges;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.DummyAudioBackend;

import static org.junit.jupiter.api.Assertions.assertSame;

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
}
