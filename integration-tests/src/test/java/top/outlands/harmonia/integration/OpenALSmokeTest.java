package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.AudioEngineState;
import top.outlands.harmonia.api.audio.PlaybackState;
import top.outlands.harmonia.api.lifecycle.ReloadReason;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.openal.OpenALBackend;
import top.outlands.harmonia.openal.OpenALBackendProvider;
import top.outlands.harmonia.spi.backend.AudioBackendProvider;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.TonePcmStream;

import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenALSmokeTest {
    @Test
    void serviceLoaderFindsOpenALBackend() {
        boolean found = ServiceLoader.load(AudioBackendProvider.class).stream()
                .anyMatch(provider -> provider.type() == OpenALBackendProvider.class);
        assertTrue(found);
    }

    @Test
    void playsPcmAndRecreatesContextThroughRealOpenAL() throws InterruptedException {
        var backend = new OpenALBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        try {
            engine.initialize();
            assertEquals(AudioEngineState.RUNNING, engine.state());

            var handle = engine.play(PlaybackRequest.pcm(TonePcmStream.defaultTone(4_410, 440.0D)));
            var source = engine.source(handle);
            assertEquals(PlaybackState.PLAYING, source.state());
            assertTrue(backend.statistics().buffersCreated() >= 1);
            assertTrue(backend.statistics().channelsCreated() >= 1);

            Thread.sleep(25L);
            engine.stop(handle);
            assertEquals(PlaybackState.STOPPED, source.state());

            engine.reload(ReloadReason.MANUAL);
            assertEquals(AudioEngineState.RUNNING, engine.state());
            assertEquals(2, backend.statistics().contextsCreated());
        } finally {
            engine.close();
        }
    }
}
