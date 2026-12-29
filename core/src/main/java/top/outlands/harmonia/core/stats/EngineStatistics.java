package top.outlands.harmonia.core.stats;

import java.util.concurrent.atomic.AtomicLong;

public final class EngineStatistics {
    private final AtomicLong completedCommands = new AtomicLong();
    private final AtomicLong failedCommands = new AtomicLong();
    private final AtomicLong droppedCommands = new AtomicLong();

    public void commandCompleted() {
        completedCommands.incrementAndGet();
    }

    public void commandFailed() {
        failedCommands.incrementAndGet();
    }

    /**
     * Records a command the audio thread never saw because the queue was full or already closed.
     *
     * @return the running total, so callers can rate-limit their own reporting
     */
    public long commandDropped() {
        return droppedCommands.incrementAndGet();
    }

    public long completedCommands() {
        return completedCommands.get();
    }

    public long failedCommands() {
        return failedCommands.get();
    }

    public long droppedCommands() {
        return droppedCommands.get();
    }
}
