package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.AudioEngineEvent;
import top.outlands.harmonia.api.lifecycle.ContextGeneration;
import top.outlands.harmonia.api.lifecycle.StopReason;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.codec.wav.WavDecoder;
import top.outlands.harmonia.spi.backend.*;
import top.outlands.harmonia.spi.codec.DecodedStream;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.DummyAudioBackend;
import top.outlands.harmonia.testkit.SilencePcmStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.ArrayList;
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

    @Test
    void turningLoopingOnAfterTheDecoderReachedEofKeepsStreaming() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        try {
            engine.initialize();
            var decoded = new WavDecoder().decode(new ByteArrayInputStream(TestAudioResources.wavMono16(4_096, 22_050)));
            long onePass = decoded.lengthFrames() * decoded.format().bytesPerFrame();
            var handle = engine.play(PlaybackRequest.stream(decoded, StreamingPolicy.BLOCK));
            var source = engine.source(handle);

            pumpOnce(engine);
            for (int i = 0; i < 200 && decoded.positionFrames() < decoded.lengthFrames(); i++) {
                Thread.sleep(5L);
            }
            assertEquals(decoded.lengthFrames(), decoded.positionFrames(), "the decoder must be at EOF");
            source.setLooping(true);
            for (int i = 0; i < 10; i++) {
                pumpOnce(engine);
            }

            assertEquals(PlaybackState.PLAYING, source.state());
            assertTrue(queuedBytes(backend) > 2 * onePass, "the stream must be fed past the end of its first pass");
            engine.stop(handle);
        } finally {
            engine.close();
        }
    }

    @Test
    void turningLoopingOffQueuesNothingBeyondTheCurrentPass() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        try {
            engine.initialize();
            var decoded = new WavDecoder().decode(new ByteArrayInputStream(TestAudioResources.wavMono16(4_096, 22_050)));
            long onePass = decoded.lengthFrames() * decoded.format().bytesPerFrame();
            var handle = engine.play(PlaybackRequest.stream(decoded, StreamingPolicy.BLOCK, true));
            var source = engine.source(handle);

            for (int i = 0; i < 10; i++) {
                pumpOnce(engine);
            }
            Thread.sleep(50L);
            long queuedBefore = queuedBytes(backend);
            source.setLooping(false);
            pumpUntilStopped(engine, source);

            assertTrue(queuedBytes(backend) - queuedBefore <= onePass,
                    "nothing after the end of the pass that is playing may be queued");
        } finally {
            engine.close();
        }
    }

    /**
     * The read-ahead means the device is already holding later passes when looping is turned off, and a backend
     * cannot drop queued buffers on its own. What it is given back must be the rest of the pass that is playing,
     * starting exactly at the playhead.
     */
    @Test
    void turningLoopingOffCutsTheDeviceQueueBackToTheEndOfThePass() throws Exception {
        var backend = new SlowDeviceBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        try {
            engine.initialize();
            byte[] wav = TestAudioResources.wavMono16(1_024, 22_050);
            byte[] pcm = pcmOf(new WavDecoder().decode(new ByteArrayInputStream(wav)));
            int onePass = pcm.length;
            var handle = engine.play(PlaybackRequest.stream(
                    new WavDecoder().decode(new ByteArrayInputStream(wav)), StreamingPolicy.BLOCK, true));
            var source = engine.source(handle);

            for (int i = 0; i < 16; i++) {
                pumpOnce(engine);
            }
            SlowStreamingChannel channel = backend.channel;
            assertEquals(SlowStreamingChannel.BUFFER_COUNT, channel.queuedBuffers(), "the device must be full");
            long playhead = channel.headStart() + channel.playedBytes();
            long passEnd = (playhead / onePass + 1) * onePass;
            assertTrue(passEnd < channel.queuedEnd(), "the pass must end inside what the device holds");
            int from = (int) (playhead % onePass);
            int to = (int) (passEnd % onePass);
            byte[] restOfPass = Arrays.copyOfRange(pcm, from, to == 0 ? onePass : to);

            source.setLooping(false);
            pumpOnce(engine);

            assertArrayEquals(restOfPass, channel.queuedSinceFlush(),
                    "the device must be given back only the rest of the pass that is playing");
            pumpUntilStopped(engine, source);
            assertArrayEquals(restOfPass, channel.queuedSinceFlush(), "nothing may be queued after the end of the pass");
        } finally {
            engine.close();
        }
    }

    /**
     * A pass that is longer than what the device can hold. By the time looping is turned off the feeder has read
     * the whole pass, but the device queue is still at its beginning, so the rest of the pass has to keep coming
     * from the read-ahead: stopping at the end of the device queue would cut the pass short.
     */
    @Test
    void turningLoopingOffFeedsTheRestOfALongPassFromTheReadAhead() throws Exception {
        var backend = new SlowDeviceBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        try {
            engine.initialize();
            byte[] wav = TestAudioResources.wavMono16(8_192, 22_050);
            byte[] pcm = pcmOf(new WavDecoder().decode(new ByteArrayInputStream(wav)));
            var decoded = new TrackingDecodedStream(new WavDecoder().decode(new ByteArrayInputStream(wav)));
            var handle = engine.play(PlaybackRequest.stream(decoded, StreamingPolicy.BLOCK, true));
            var source = engine.source(handle);

            for (int i = 0; i < 16; i++) {
                pumpOnce(engine);
            }
            SlowStreamingChannel channel = backend.channel;
            assertTrue(channel.queuedEnd() < pcm.length, "the device must not hold the whole pass yet");
            for (int i = 0; i < 200 && decoded.restarts.get() == 0; i++) {
                Thread.sleep(5L);
            }
            assertTrue(decoded.restarts.get() > 0, "the feeder must have read the first pass to its end");

            source.setLooping(false);
            pumpOnce(engine);
            pumpUntilStopped(engine, source);

            assertArrayEquals(pcm, channel.queuedSinceFlush(),
                    "the whole pass must reach the device, and nothing after it");
        } finally {
            engine.close();
        }
    }

    private static byte[] pcmOf(DecodedStream stream) throws IOException {
        var output = new ByteArrayOutputStream();
        byte[] chunk = new byte[4_096];
        int read;
        while ((read = stream.read(chunk, 0, chunk.length)) != -1) {
            output.write(chunk, 0, read);
        }
        return output.toByteArray();
    }

    private static long queuedBytes(DummyAudioBackend backend) {
        return backend.operations().stream()
                .filter(op -> op.startsWith("queueStream:"))
                .mapToLong(op -> Long.parseLong(op.substring(op.lastIndexOf(':') + 1)))
                .sum();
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

    private static final class SlowDeviceBackend implements AudioBackend {
        private final AudioBackend delegate = new DummyAudioBackend();
        private final SlowStreamingChannel channel = new SlowStreamingChannel();

        @Override
        public String name() {
            return delegate.name();
        }

        @Override
        public BackendDevice openDevice() throws Exception {
            return delegate.openDevice();
        }

        @Override
        public BackendContext createContext(BackendDevice device, ContextGeneration generation) throws Exception {
            return delegate.createContext(device, generation);
        }

        @Override
        public BackendBuffer createBuffer(BackendContext context, AudioBuffer buffer) throws Exception {
            return delegate.createBuffer(context, buffer);
        }

        @Override
        public BackendChannel createChannel(BackendContext context, BackendBuffer buffer, PlaybackRequest request)
                throws Exception {
            return delegate.createChannel(context, buffer, request);
        }

        @Override
        public BackendStreamingChannel createStreamingChannel(
                BackendContext context,
                PcmFormat format,
                PlaybackRequest request
        ) {
            return channel;
        }
    }

    /**
     * A streaming channel that behaves like a device playing at a fixed rate: it holds four buffers, finishes one
     * every fifth update, and is half way into the oldest one in between.
     */
    private static final class SlowStreamingChannel implements BackendStreamingChannel {
        private static final int BUFFER_SIZE = 1_024;
        private static final int BUFFER_COUNT = 4;

        private final ArrayDeque<byte[]> queued = new ArrayDeque<>();
        private final List<byte[]> queuedSinceFlush = new ArrayList<>();
        private int updates;
        private long releasedBytes;
        private boolean playing;
        private boolean closed;

        long headStart() {
            return releasedBytes;
        }

        long queuedEnd() {
            long end = releasedBytes;
            for (byte[] chunk : queued) {
                end += chunk.length;
            }
            return end;
        }

        byte[] queuedSinceFlush() {
            var output = new ByteArrayOutputStream();
            for (byte[] chunk : queuedSinceFlush) {
                output.writeBytes(chunk);
            }
            return output.toByteArray();
        }

        @Override
        public AudioChannelId id() {
            return new AudioChannelId(1);
        }

        @Override
        public int bufferSize() {
            return BUFFER_SIZE;
        }

        @Override
        public int bufferCount() {
            return BUFFER_COUNT;
        }

        @Override
        public int queuedBuffers() {
            return queued.size();
        }

        @Override
        public int queue(byte[] pcmData, int offset, int length) {
            if (closed || queued.size() >= BUFFER_COUNT || length <= 0 || length > BUFFER_SIZE) {
                return 0;
            }
            byte[] data = Arrays.copyOfRange(pcmData, offset, offset + length);
            queued.addLast(data);
            queuedSinceFlush.add(data);
            return length;
        }

        @Override
        public int processedBuffers() {
            if (++updates % 5 != 0 || queued.isEmpty()) {
                return 0;
            }
            releasedBytes += queued.pollFirst().length;
            return 1;
        }

        @Override
        public long playedBytes() {
            byte[] head = queued.peekFirst();
            if (head == null) {
                return 0;
            }
            int into = head.length / 2;
            return into - into % 2;
        }

        @Override
        public boolean hasUnderrun() {
            return false;
        }

        @Override
        public void flush() {
            queued.clear();
            queuedSinceFlush.clear();
            playing = false;
        }

        @Override
        public void play() {
            playing = true;
        }

        @Override
        public void pause() {
            playing = false;
        }

        @Override
        public void stop() {
            playing = false;
        }

        @Override
        public void rewind() {
            playing = false;
        }

        @Override
        public boolean playing() {
            return playing;
        }

        @Override
        public void setVolume(float volume) {
        }

        @Override
        public void setPitch(float pitch) {
        }

        @Override
        public void setPosition(AudioPosition position) {
        }

        @Override
        public void setVelocity(AudioVelocity velocity) {
        }

        @Override
        public void setAttenuation(AttenuationModel attenuation) {
        }

        @Override
        public void setRolloff(RolloffModel rolloff) {
        }

        @Override
        public void setLooping(boolean looping) {
        }

        @Override
        public void setRelative(boolean relative) {
        }

        @Override
        public void close() {
            closed = true;
            queued.clear();
        }
    }

    private static final class TrackingDecodedStream implements DecodedStream {
        private final DecodedStream delegate;
        private final AtomicInteger closes = new AtomicInteger();
        private final AtomicInteger restarts = new AtomicInteger();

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
            if (frameIndex == 0) {
                restarts.incrementAndGet();
            }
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
