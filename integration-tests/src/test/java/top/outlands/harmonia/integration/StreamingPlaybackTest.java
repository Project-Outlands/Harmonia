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
import top.outlands.harmonia.spi.codec.DecodedStream;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.DummyAudioBackend;
import top.outlands.harmonia.testkit.SilencePcmStream;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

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
    void pausedStreamStaysPausedUntilResumed() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        try {
            engine.initialize();
            // Longer than one backend buffer, so that a pump after the resume still has data to queue.
            var wav = TestAudioResources.wavMono16(66_150, 22_050);
            var decoded = new WavDecoder().decode(new ByteArrayInputStream(wav));
            var handle = engine.play(PlaybackRequest.stream(decoded, StreamingPolicy.DROP_OLDEST));
            var source = engine.source(handle);

            for (int i = 0; i < 20 && playOperations(backend) == 0; i++) {
                pumpOnce(engine);
                Thread.sleep(10L);
            }
            assertEquals(1L, playOperations(backend));

            engine.pause(handle);
            for (int i = 0; i < 40; i++) {
                pumpOnce(engine);
                Thread.sleep(10L);
            }

            assertEquals(PlaybackState.PAUSED, source.state());
            assertEquals(1L, playOperations(backend), "a paused stream must not be started again");

            engine.resume(handle);
            assertEquals(PlaybackState.PLAYING, source.state());
            pumpOnce(engine);
            assertEquals(PlaybackState.PLAYING, source.state());
            assertEquals(2L, playOperations(backend), "resume is the only call that starts the channel again");
            pumpUntilStopped(engine, source);
        } finally {
            engine.close();
        }
    }

    @Test
    void naturallyEndedStreamClosesItsDecoderAndChannelOnce() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        try {
            engine.initialize();
            var decoded = new TrackingDecodedStream(new WavDecoder().decode(
                    new ByteArrayInputStream(TestAudioResources.wavMono16(4_096, 22_050))));
            var handle = engine.play(PlaybackRequest.stream(decoded, StreamingPolicy.DROP_OLDEST));

            pumpUntilStopped(engine, engine.source(handle));

            assertEquals(1, decoded.closes.get(), "the decoder must be closed exactly once");
            assertFalse(decoded.isOpen());
            assertEquals(1L, closeOperations(backend), "the channel must be closed exactly once");
        } finally {
            engine.close();
        }
    }

    @Test
    void aFailingStreamEndsWithFailureAndIsClosedOnce() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var format = new PcmFormat(22_050, 1, 16, ByteOrder.LITTLE_ENDIAN, true);
            var stream = new FailingDecodedStream(format);
            var handle = engine.play(PlaybackRequest.stream(stream, StreamingPolicy.DROP_OLDEST));

            pumpUntilStopped(engine, engine.source(handle));

            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(handle, StopReason.FAILURE)));
            assertEquals(1, stream.closes.get());
            assertEquals(1L, closeOperations(backend));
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

    private static long playOperations(DummyAudioBackend backend) {
        return backend.operations().stream().filter(op -> op.startsWith("playStream:")).count();
    }

    private static long closeOperations(DummyAudioBackend backend) {
        return backend.operations().stream().filter(op -> op.startsWith("closeStream:")).count();
    }

    private static void pumpOnce(top.outlands.harmonia.api.AudioEngine engine) throws Exception {
        engine.update(System.nanoTime());
        engine.executeOnAudioThread(() -> null);
    }

    private static final class TrackingDecodedStream implements DecodedStream {
        private final DecodedStream delegate;
        private final AtomicInteger closes = new AtomicInteger();

        private TrackingDecodedStream(DecodedStream delegate) {
            this.delegate = delegate;
        }

        @Override
        public PcmFormat format() {
            return delegate.format();
        }

        @Override
        public int read(byte[] target, int offset, int length) {
            return delegate.read(target, offset, length);
        }

        @Override
        public long lengthFrames() {
            return delegate.lengthFrames();
        }

        @Override
        public long positionFrames() {
            return delegate.positionFrames();
        }

        @Override
        public void seekFrames(long frameIndex) throws IOException {
            delegate.seekFrames(frameIndex);
        }

        @Override
        public boolean isOpen() {
            return delegate.isOpen();
        }

        @Override
        public void close() {
            closes.incrementAndGet();
            delegate.close();
        }
    }

    private static final class FailingDecodedStream implements DecodedStream {
        private final PcmFormat format;
        private final AtomicInteger closes = new AtomicInteger();
        private boolean firstRead = true;

        private FailingDecodedStream(PcmFormat format) {
            this.format = format;
        }

        @Override
        public PcmFormat format() {
            return format;
        }

        @Override
        public int read(byte[] target, int offset, int length) {
            if (!firstRead) {
                throw new IllegalStateException("decoder exploded");
            }
            firstRead = false;
            int count = Math.min(length, 512);
            Arrays.fill(target, offset, offset + count, (byte) 0);
            return count;
        }

        @Override
        public long lengthFrames() {
            return -1;
        }

        @Override
        public long positionFrames() {
            return 0;
        }

        @Override
        public void seekFrames(long frameIndex) {
        }

        @Override
        public boolean isOpen() {
            return closes.get() == 0;
        }

        @Override
        public void close() {
            closes.incrementAndGet();
        }
    }
}
