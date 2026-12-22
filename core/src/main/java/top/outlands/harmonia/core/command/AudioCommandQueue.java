package top.outlands.harmonia.core.command;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public final class AudioCommandQueue {
    private final BlockingQueue<AudioCommandEnvelope> queue;

    public AudioCommandQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.queue = new ArrayBlockingQueue<>(capacity);
    }

    public boolean offer(AudioCommandEnvelope envelope) {
        return queue.offer(envelope);
    }

    public AudioCommandEnvelope poll(long timeout, TimeUnit unit) throws InterruptedException {
        return queue.poll(timeout, unit);
    }

    public int size() {
        return queue.size();
    }

    public void drainTo(java.util.Collection<? super AudioCommandEnvelope> target) {
        queue.drainTo(target);
    }
}
