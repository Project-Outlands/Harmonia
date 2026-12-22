package top.outlands.harmonia.openal;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class OpenALStatistics {
    private final AtomicInteger devicesOpened = new AtomicInteger();
    private final AtomicInteger contextsCreated = new AtomicInteger();
    private final AtomicInteger buffersCreated = new AtomicInteger();
    private final AtomicInteger channelsCreated = new AtomicInteger();
    private final AtomicLong bytesUploaded = new AtomicLong();

    public void deviceOpened() {
        devicesOpened.incrementAndGet();
    }

    public void contextCreated() {
        contextsCreated.incrementAndGet();
    }

    public void bufferCreated(long bytes) {
        buffersCreated.incrementAndGet();
        bytesUploaded.addAndGet(bytes);
    }

    public void channelCreated() {
        channelsCreated.incrementAndGet();
    }

    public int devicesOpened() {
        return devicesOpened.get();
    }

    public int contextsCreated() {
        return contextsCreated.get();
    }

    public int buffersCreated() {
        return buffersCreated.get();
    }

    public int channelsCreated() {
        return channelsCreated.get();
    }

    public long bytesUploaded() {
        return bytesUploaded.get();
    }
}
