package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.core.stream.PcmRingBuffer;

import java.nio.ByteOrder;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class PcmRingBufferTest {
    private static final PcmFormat FORMAT = new PcmFormat(
            44_100,
            1,
            16,
            ByteOrder.LITTLE_ENDIAN,
            true
    );

    @Test
    void wrapsAroundWithoutLosingData() {
        var buffer = new PcmRingBuffer(FORMAT, 8);
        assertEquals(4, buffer.write(new byte[] {1, 2, 3, 4}, 0, 4, StreamingPolicy.BLOCK));
        assertEquals(4, buffer.write(new byte[] {5, 6, 7, 8}, 0, 4, StreamingPolicy.BLOCK));

        byte[] output = new byte[8];
        assertEquals(8, buffer.read(output, 0, 8));
        assertArrayEquals(new byte[] {1, 2, 3, 4, 5, 6, 7, 8}, output);
    }

    @Test
    void dropOldestEvictsOldFrames() {
        var buffer = new PcmRingBuffer(FORMAT, 8);
        buffer.write(new byte[] {1, 2, 3, 4, 5, 6, 7, 8}, 0, 8, StreamingPolicy.DROP_OLDEST);
        buffer.write(new byte[] {9, 10, 11, 12}, 0, 4, StreamingPolicy.DROP_OLDEST);

        byte[] output = new byte[8];
        assertEquals(8, buffer.read(output, 0, 8));
        assertArrayEquals(new byte[] {5, 6, 7, 8, 9, 10, 11, 12}, output);
    }

    @Test
    void closeWakesBlockedWriter() throws Exception {
        var buffer = new PcmRingBuffer(FORMAT, 4);
        buffer.write(new byte[] {1, 2, 3, 4}, 0, 4, StreamingPolicy.BLOCK);
        var started = new CountDownLatch(1);
        var result = new java.util.concurrent.atomic.AtomicInteger(-1);
        Thread writer = new Thread(() -> {
            started.countDown();
            result.set(buffer.write(new byte[] {5, 6, 7, 8}, 0, 4, StreamingPolicy.BLOCK));
        });
        writer.start();
        assertTrue(started.await(1, TimeUnit.SECONDS));
        buffer.close();
        writer.join(1_000);
        assertFalse(writer.isAlive());
        assertEquals(-1, result.get());
    }
}
