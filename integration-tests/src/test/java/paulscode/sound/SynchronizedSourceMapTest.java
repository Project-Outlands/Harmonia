package paulscode.sound;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class SynchronizedSourceMapTest {
    @Test
    void mapAndThreadSyncLockOrderDoesNotDeadlock() throws Exception {
        var map = new SynchronizedSourceMap();
        map.put("source", new Source(false, false, false, "source", null, null,
                0.0F, 0.0F, 0.0F, 0, 0.0F, false));
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var threadSyncFirst = executor.submit(() -> {
                start.await();
                for (int i = 0; i < 20_000; i++) {
                    synchronized (SoundSystemConfig.THREAD_SYNC) {
                        map.get("source");
                        map.values();
                    }
                }
                return null;
            });
            var mapFirst = executor.submit(() -> {
                start.await();
                for (int i = 0; i < 20_000; i++) {
                    map.get("source");
                    map.values();
                }
                return null;
            });

            start.countDown();
            assertDoesNotThrow(() -> threadSyncFirst.get(5, TimeUnit.SECONDS));
            assertDoesNotThrow(() -> mapFirst.get(5, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
        }
    }
}
