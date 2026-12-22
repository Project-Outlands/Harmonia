package top.outlands.harmonia.core.stats;

import java.util.concurrent.atomic.AtomicLong;

public final class EngineStatistics {
    private final AtomicLong completedCommands = new AtomicLong();
    private final AtomicLong failedCommands = new AtomicLong();

    public void commandCompleted() {
        completedCommands.incrementAndGet();
    }

    public void commandFailed() {
        failedCommands.incrementAndGet();
    }

    public long completedCommands() {
        return completedCommands.get();
    }

    public long failedCommands() {
        return failedCommands.get();
    }
}
