package top.outlands.harmonia.core.stats;

import java.util.concurrent.atomic.AtomicLong;

public final class EngineStatistics {
    private final AtomicLong completedCommands = new AtomicLong();
    private final AtomicLong failedCommands = new AtomicLong();
    private final AtomicLong droppedCommands = new AtomicLong();
    private final AtomicLong channelLimitEvictions = new AtomicLong();
    private final AtomicLong channelLimitRefusals = new AtomicLong();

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

    /** Records a source that was stopped to make room in a full channel pool. */
    public void channelLimitEvicted() {
        channelLimitEvictions.incrementAndGet();
    }

    /** Records a source that was not started because its channel pool was full. */
    public void channelLimitRefused() {
        channelLimitRefusals.incrementAndGet();
    }

    public long channelLimitEvictions() {
        return channelLimitEvictions.get();
    }

    public long channelLimitRefusals() {
        return channelLimitRefusals.get();
    }
}
