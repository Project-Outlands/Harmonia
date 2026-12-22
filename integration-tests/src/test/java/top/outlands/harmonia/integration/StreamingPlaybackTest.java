package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.audio.PlaybackState;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.AudioEngineEvent;
import top.outlands.harmonia.api.lifecycle.StopReason;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.codec.wav.WavDecoder;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.DummyAudioBackend;
import top.outlands.harmonia.testkit.SilencePcmStream;

import java.io.ByteArrayInputStream;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

class StreamingPlaybackTest {
    @Test
    void streamsPcmToBackendAndEnds() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var handle = engine.play(PlaybackRequest.stream(
                    SilencePcmStream.defaultSilence(4_096),
                    StreamingPolicy.DROP_OLDEST
            ));
            var source = engine.source(handle);

            pumpUntilStopped(engine, source);

            assertEquals(PlaybackState.STOPPED, source.state());
            assertTrue(backend.operations().stream().anyMatch(op -> op.startsWith("queueStream:")));
            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(handle, StopReason.PLAYBACK_ENDED)));
        } finally {
            engine.close();
        }
    }

    @Test
    void rawPcmCanBeFedAndFinished() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        try {
            engine.initialize();
            var format = new PcmFormat(44_100, 1, 16, ByteOrder.LITTLE_ENDIAN, true);
            var handle = engine.openRawStream(format, StreamingPolicy.DROP_OLDEST);
            var source = engine.source(handle);

            engine.feedRawAudioData(handle, new byte[1_024]);
            pumpOnce(engine);
            engine.finishRawInput(handle);
            pumpUntilStopped(engine, source);

            assertEquals(PlaybackState.STOPPED, source.state());
            assertTrue(backend.operations().stream().anyMatch(op -> op.startsWith("queueStream:")));
        } finally {
            engine.close();
        }
    }

    @Test
    void loopingDecodedStreamDoesNotEnd() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        try {
            engine.initialize();
            var wav = TestAudioResources.wavMono16(128, 22_050);
            var decoded = new WavDecoder().decode(new ByteArrayInputStream(wav));
            var handle = engine.play(PlaybackRequest.stream(decoded, StreamingPolicy.DROP_OLDEST, true));
            var source = engine.source(handle);

            for (int i = 0; i < 20; i++) {
                pumpOnce(engine);
                assertEquals(PlaybackState.PLAYING, source.state());
            }

            source.seek(0);
            pumpOnce(engine);
            assertEquals(PlaybackState.PLAYING, source.state());
            engine.stop(handle);
        } finally {
            engine.close();
        }
    }

    @Test
    void streamsOggResourceThroughDecoderAndBackend() throws Exception {
        var backend = new DummyAudioBackend();
        var resources = Map.of("sounds/music.ogg", TestAudioResources.oggTone());
        var engine = AudioTestFixtures.newEngine(backend, TestAudioResources.resolver(resources));
        try {
            engine.initialize();
            var handle = engine.play(PlaybackRequest.streamingResource(
                    AudioResourceKey.minecraft("sounds/music.ogg"),
                    StreamingPolicy.DROP_OLDEST
            ));
            var source = engine.source(handle);

            pumpUntilStopped(engine, source);

            assertEquals(PlaybackState.STOPPED, source.state());
            assertTrue(backend.operations().stream().anyMatch(op -> op.startsWith("queueStream:")));
        } finally {
            engine.close();
        }
    }

    @Test
    void reportsUnderrunForStarvedRawStream() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var format = new PcmFormat(44_100, 1, 16, ByteOrder.LITTLE_ENDIAN, true);
            var handle = engine.openRawStream(format, StreamingPolicy.DROP_OLDEST);
            engine.feedRawAudioData(handle, new byte[256]);
            pumpOnce(engine);
            pumpOnce(engine);

            assertTrue(events.stream().anyMatch(event -> event instanceof AudioEngineEvent.StreamUnderrunEvent));
            engine.finishRawInput(handle);
            pumpUntilStopped(engine, engine.source(handle));
        } finally {
            engine.close();
        }
    }

    private static void pumpUntilStopped(
            top.outlands.harmonia.api.AudioEngine engine,
            top.outlands.harmonia.api.audio.AudioSource source
    ) throws Exception {
        for (int i = 0; i < 200 && source.state() != PlaybackState.STOPPED; i++) {
            pumpOnce(engine);
            Thread.sleep(2L);
        }
        assertEquals(PlaybackState.STOPPED, source.state());
    }

    private static void pumpOnce(top.outlands.harmonia.api.AudioEngine engine) throws Exception {
        engine.update(System.nanoTime());
        engine.executeOnAudioThread(() -> null);
    }
}
