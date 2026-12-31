package top.outlands.harmonia.core.stream;

import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.stream.StreamingPolicy;

import java.util.Objects;

public final class PcmRingBuffer {
    private final byte[] buffer;
    private final int frameSize;
    private int readPosition;
    private int writePosition;
    private int size;
    private long droppedBytes;
    private boolean closed;

    public PcmRingBuffer(PcmFormat format, int capacityBytes) {
        Objects.requireNonNull(format, "format");
        int frameSize = format.bytesPerFrame();
        if (capacityBytes <= 0 || capacityBytes % frameSize != 0) {
            throw new IllegalArgumentException("capacity must be a positive multiple of the PCM frame size");
        }
        this.buffer = new byte[capacityBytes];
        this.frameSize = frameSize;
    }

    public int write(byte[] data, int offset, int length, StreamingPolicy policy) {
        validateWrite(data, offset, length);
        synchronized (this) {
            if (closed) {
                return -1;
            }
            int remaining = length;
            while (remaining > 0) {
                int free = buffer.length - size;
                if (free >= remaining) {
                    copyWrite(data, offset, remaining);
                    size += remaining;
                    notifyAll();
                    return length;
                }
                if (policy == StreamingPolicy.BLOCK) {
                    try {
                        wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return -1;
                    }
                    if (closed) {
                        return -1;
                    }
                } else if (policy == StreamingPolicy.DROP_OLDEST) {
                    int toDrop = Math.min(size, remaining - free);
                    dropOldest(toDrop);
                } else if (policy == StreamingPolicy.FAIL) {
                    return -1;
                } else {
                    throw new IllegalArgumentException("Unsupported streaming policy: " + policy);
                }
            }
            return length;
        }
    }

    public synchronized int read(byte[] target, int offset, int length) {
        if (length == 0) {
            return 0;
        }
        if (size == 0) {
            return closed ? -1 : 0;
        }
        int count = Math.min(length, size);
        int first = Math.min(count, buffer.length - readPosition);
        System.arraycopy(buffer, readPosition, target, offset, first);
        System.arraycopy(buffer, 0, target, offset + first, count - first);
        readPosition = (readPosition + count) % buffer.length;
        size -= count;
        notifyAll();
        return count;
    }

    public synchronized int available() {
        return size;
    }

    public synchronized int capacity() {
        return buffer.length;
    }

    public synchronized int frameSize() {
        return frameSize;
    }

    public synchronized void clear() {
        readPosition = 0;
        writePosition = 0;
        size = 0;
        notifyAll();
    }

    public synchronized void close() {
        closed = true;
        notifyAll();
    }

    public synchronized boolean isClosed() {
        return closed;
    }

    /** How much audio {@link StreamingPolicy#DROP_OLDEST} has thrown away since this buffer was created. */
    public synchronized long droppedBytes() {
        return droppedBytes;
    }

    private void validateWrite(byte[] data, int offset, int length) {
        if (data == null) {
            throw new NullPointerException("data");
        }
        if (offset < 0 || length < 0 || offset + length > data.length) {
            throw new IndexOutOfBoundsException("Invalid byte range");
        }
        if (length % frameSize != 0) {
            throw new IllegalArgumentException("PCM writes must contain complete frames");
        }
        if (length > buffer.length) {
            throw new IllegalArgumentException("PCM write exceeds ring buffer capacity");
        }
    }

    private void copyWrite(byte[] data, int offset, int length) {
        int first = Math.min(length, buffer.length - writePosition);
        System.arraycopy(data, offset, buffer, writePosition, first);
        System.arraycopy(data, offset + first, buffer, 0, length - first);
        writePosition = (writePosition + length) % buffer.length;
    }

    private void dropOldest(int byteCount) {
        int toDrop = byteCount - byteCount % frameSize;
        if (toDrop <= 0) {
            return;
        }
        readPosition = (readPosition + toDrop) % buffer.length;
        size -= toDrop;
        droppedBytes += toDrop;
    }
}
