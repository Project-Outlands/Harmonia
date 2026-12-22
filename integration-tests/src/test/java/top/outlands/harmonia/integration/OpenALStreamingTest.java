package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.audio.AudioSource;
import top.outlands.harmonia.api.audio.PlaybackState;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.openal.OpenALBackend;
import top.outlands.harmonia.testkit.AudioTestFixtures;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenALStreamingTest {
    @Test
    void streamsOggThroughRealOpenAlQueue() throws Exception {
        var resources = Map.of("sounds/stream.ogg", TestAudioResources.oggTone());
        var backend = new OpenALBackend();
        var engine = AudioTestFixtures.newEngine(backend, TestAudioResources.resolver(resources));
        try {
            engine.initialize();
            var handle = engine.play(PlaybackRequest.streamingResource(
                    AudioResourceKey.minecraft("sounds/stream.ogg"),
                    StreamingPolicy.DROP_OLDEST
            ));
            AudioSource source = engine.source(handle);

            for (int i = 0; i < 400 && source.state() != PlaybackState.STOPPED; i++) {
                engine.update(System.nanoTime());
                engine.executeOnAudioThread(() -> null);
                Thread.sleep(2L);
            }

            assertEquals(PlaybackState.STOPPED, source.state());
            assertTrue(backend.statistics().channelsCreated() >= 1);
        } finally {
            engine.close();
        }
    }
}
