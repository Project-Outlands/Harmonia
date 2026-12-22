package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.core.scheduler.AudioThreadExecutor;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AudioThreadExecutorTest {
    @Test
    void executesTasksAndTracksQueue() {
        var executor = new AudioThreadExecutor(8, command -> { }, error -> { });
        try {
            int result = executor.execute(() -> 42);
            assertEquals(42, result);
            assertEquals(0, executor.queuedCommands());
            assertEquals(1, executor.completedCommands());
        } finally {
            executor.close();
        }
    }

    @Test
    void rejectsTasksWhenBoundedQueueIsFull() throws Exception {
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var executor = new AudioThreadExecutor(1, command -> { }, error -> { });
        try {
            var first = executor.submit(() -> {
                started.countDown();
                release.await();
                return 1;
            });
            assertTrue(started.await(1, TimeUnit.SECONDS));

            var second = executor.submit(() -> 2);
            var rejected = executor.submit(() -> 3);

            assertTrue(rejected.isCompletedExceptionally());
            release.countDown();
            assertEquals(1, first.get(1, TimeUnit.SECONDS));
            assertEquals(2, second.get(1, TimeUnit.SECONDS));
        } finally {
            release.countDown();
            executor.close();
        }
    }

    @Test
    void rejectsTasksAfterClose() {
        var executor = new AudioThreadExecutor(8, command -> { }, error -> { });
        executor.close();

        assertThrows(AudioException.class, () -> executor.execute(() -> 42));
    }
}
