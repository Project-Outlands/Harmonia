package top.outlands.harmonia.core.stream;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.audio.AudioChannelId;
import top.outlands.harmonia.api.audio.AudioSourceId;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.ContextGeneration;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.spi.codec.DecodedStream;
import top.outlands.harmonia.testkit.DummyStreamingChannel;

import java.nio.ByteOrder;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link StreamSession} on its own, for what cannot be observed through the engine: the pass ends its feeder
 * tracks. The test is in this package so that it can ask for them.
 */
class StreamSessionTest {
    private static final PcmFormat FORMAT = new PcmFormat(22_050, 1, 16, ByteOrder.LITTLE_ENDIAN, true);
    private static final int PASS_BYTES = 128 * FORMAT.bytesPerFrame();
    private static final int RING_CAPACITY = 256 * PASS_BYTES;

    /**
     * A short looping stream that is paused right after it starts. Nothing reads from the ring, so the feeder
     * fills it and then drops audio for as long as it is left alone: the pass ends it recorded up to that point
     * describe audio nobody can play any more, and must not pile up while playback stands still.
     */
    @Test
    void passEndsStopGrowingOnceAPausedLoopingStreamHasDroppedAudio() throws Exception {
        var stream = new CountingDecodedStream(new byte[PASS_BYTES]);
        var ring = new PcmRingBuffer(FORMAT, RING_CAPACITY);
        var session = new StreamSession(
                new PlaybackHandle(new AudioSourceId(1), new AudioChannelId(1), ContextGeneration.initial(), 1),
                PlaybackRequest.stream(stream, StreamingPolicy.DROP_OLDEST, true),
                ring,
                new DummyStreamingChannel(new AudioChannelId(1), FORMAT, 1_024, 4, new CopyOnWriteArrayList<>()),
                event -> { });
        try {
            session.start();
            session.pump();
            session.pause();

            // One pass more than the ring can hold, so that it has to drop, and two more for the feeder to
            // reach the end of a pass with dropped audio behind it.
            int restartsNeeded = RING_CAPACITY / PASS_BYTES + 3;
            for (int i = 0; i < 400 && stream.restarts.get() < restartsNeeded; i++) {
                Thread.sleep(5L);
            }
            assertTrue(stream.restarts.get() >= restartsNeeded, "the feeder must have looped past what the ring holds");
            assertTrue(ring.droppedBytes() > 0, "the ring must have dropped audio");

            assertEquals(0, session.trackedPassEnds(),
                    "pass ends of dropped audio must not be kept: nothing can be played from them");
        } finally {
            session.close();
        }
    }

    /** One pass of PCM in memory, counting how often it was started over. */
    private static final class CountingDecodedStream implements DecodedStream {
        private final byte[] pcm;
        private final AtomicInteger restarts = new AtomicInteger();
        private int position;
        private boolean open = true;

        private CountingDecodedStream(byte[] pcm) {
            this.pcm = pcm;
        }

        @Override
        public PcmFormat format() {
            return FORMAT;
        }

        @Override
        public int read(byte[] target, int offset, int length) {
            if (position >= pcm.length) {
                return -1;
            }
            int count = Math.min(length, pcm.length - position);
            System.arraycopy(pcm, position, target, offset, count);
            position += count;
            return count;
        }

        @Override
        public long lengthFrames() {
            return pcm.length / FORMAT.bytesPerFrame();
        }

        @Override
        public long positionFrames() {
            return position / FORMAT.bytesPerFrame();
        }

        @Override
        public void seekFrames(long frameIndex) {
            position = (int) (frameIndex * FORMAT.bytesPerFrame());
            restarts.incrementAndGet();
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public void close() {
            open = false;
        }
    }
}
