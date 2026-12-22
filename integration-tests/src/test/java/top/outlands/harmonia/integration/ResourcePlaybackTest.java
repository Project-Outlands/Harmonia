package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.audio.PlaybackState;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.openal.OpenALBackend;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.DummyAudioBackend;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ResourcePlaybackTest {
    @Test
    void cachesDecodedResourceAcrossPlaybacks() throws Exception {
        byte[] wav = TestAudioResources.wavMono16(128, 22_050);
        var resolves = new AtomicInteger();
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> {
            resolves.incrementAndGet();
            return new ByteArrayInputStream(wav);
        });
        try {
            engine.initialize();
            var request = PlaybackRequest.resource(AudioResourceKey.minecraft("sounds/test.wav"));

            var first = engine.play(request);
            assertEquals(PlaybackState.PLAYING, engine.source(first).state());
            engine.stop(first);

            var second = engine.play(request);
            assertEquals(PlaybackState.PLAYING, engine.source(second).state());
            engine.stop(second);

            assertEquals(1, resolves.get());
            assertEquals(2, backend.buffersCreated());
        } finally {
            engine.close();
        }
    }

    @Test
    void rejectsUnknownResourceExtension() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[] {1, 2, 3}));
        try {
            engine.initialize();
            assertThrows(AudioException.class, () -> engine.play(
                    PlaybackRequest.resource(AudioResourceKey.minecraft("sounds/test.unknown"))
            ));
        } finally {
            engine.close();
        }
    }

    @Test
    void playsWavAndOggThroughRealOpenAl() throws Exception {
        var resources = Map.of(
                "sounds/test.wav", TestAudioResources.wavMono16(4_410, 44_100),
                "sounds/test.ogg", TestAudioResources.oggTone()
        );
        var backend = new OpenALBackend();
        var engine = AudioTestFixtures.newEngine(backend, TestAudioResources.resolver(resources));
        try {
            engine.initialize();

            var wavHandle = engine.play(PlaybackRequest.resource(AudioResourceKey.minecraft("sounds/test.wav")));
            assertEquals(PlaybackState.PLAYING, engine.source(wavHandle).state());
            engine.stop(wavHandle);

            var oggHandle = engine.play(PlaybackRequest.resource(AudioResourceKey.minecraft("sounds/test.ogg")));
            assertEquals(PlaybackState.PLAYING, engine.source(oggHandle).state());
            engine.stop(oggHandle);

            assertTrue(backend.statistics().bytesUploaded() > 0);
        } finally {
            engine.close();
        }
    }
}
