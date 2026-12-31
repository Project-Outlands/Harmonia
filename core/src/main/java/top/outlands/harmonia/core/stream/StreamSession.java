package top.outlands.harmonia.core.stream;

import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.lifecycle.AudioEngineEvent;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.spi.backend.BackendStreamingChannel;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;

public final class StreamSession {
    private static final System.Logger LOGGER = System.getLogger(StreamSession.class.getName());

    private final PlaybackHandle handle;
    private final PlaybackRequest request;
    private final PcmRingBuffer ringBuffer;
    private final BackendStreamingChannel channel;
    private final Consumer<AudioEngineEvent> eventPublisher;
    private final byte[] pending;
    private final int frameSize;
    private int pendingSize;
    private volatile boolean inputFinished;
    private volatile boolean closed;
    private volatile boolean ended;
    private volatile boolean everPlayed;
    private volatile boolean paused;
    private volatile boolean looping;
    // The feeder is at the end of a decoded pass and stays there for as long as looping is off, so that turning
    // looping back on can still continue the stream.
    private volatile boolean atPassEnd;
    // The audio thread decided that nothing more may be queued, and the feeder must not read ahead either.
    private volatile boolean feederHeld;
    private volatile Throwable failure;
    // Feeder state, guarded by ringBuffer. Positions are byte offsets into the audio the feeder has produced
    // since the last seek; the audio thread counts the same stream in queuedTotal.
    private final ArrayDeque<Long> passEnds = new ArrayDeque<>();
    private long writtenTotal;
    private long seekGeneration;
    // Audio thread state. deviceChunks mirrors what is queued on the device, oldest first, so that a pass end
    // that already reached the device can be cut back to.
    private final Object positionLock = new Object();
    private final ArrayDeque<QueuedChunk> deviceChunks = new ArrayDeque<>();
    private long deviceBytes;
    private long queuedTotal;
    private long limit = -1;
    private long underruns;
    private Thread feeder;

    public StreamSession(
            PlaybackHandle handle,
            PlaybackRequest request,
            PcmRingBuffer ringBuffer,
            BackendStreamingChannel channel,
            Consumer<AudioEngineEvent> eventPublisher
    ) {
        this.handle = Objects.requireNonNull(handle, "handle");
        this.request = Objects.requireNonNull(request, "request");
        this.ringBuffer = Objects.requireNonNull(ringBuffer, "ringBuffer");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
        this.looping = request.looping();
        this.frameSize = request.stream().format().bytesPerFrame();
        int pendingCapacity = channel.bufferSize() - channel.bufferSize() % frameSize;
        this.pending = new byte[pendingCapacity];
    }

    public PlaybackHandle handle() {
        return handle;
    }

    public void start() {
        if (request.stream() == null || request.stream() instanceof RawPcmStream || feeder != null) {
            return;
        }
        feeder = new Thread(this::feedLoop, "harmonia-stream-" + handle.sourceId().value());
        feeder.setDaemon(true);
        feeder.start();
    }

    public void pump() {
        // A paused session is left alone: the channel reports itself as not playing, and starting it again from
        // here would turn an explicit pause into a resume.
        if (closed || ended || paused) {
            return;
        }
        long playhead = playhead();
        dropPassedPassEnds(playhead);
        if (everPlayed && channel.hasUnderrun()) {
            underruns++;
            eventPublisher.accept(new AudioEngineEvent.StreamUnderrunEvent(handle, underruns));
        }

        boolean cut = limit >= 0 && queuedTotal >= limit;
        if (!cut && pendingSize == 0 && ringBuffer.available() > 0) {
            int read = ringBuffer.read(pending, 0, pending.length);
            if (read > 0) {
                pendingSize = read;
            } else if (read < 0) {
                inputFinished = true;
            }
        }

        if (pendingSize > 0) {
            int length = pendingSize;
            if (limit >= 0) {
                length = (int) Math.min(length, limit - queuedTotal);
            }
            if (length > 0) {
                int queued = channel.queue(pending, 0, length);
                if (queued > 0) {
                    deviceChunks.addLast(new QueuedChunk(queuedTotal, Arrays.copyOf(pending, queued)));
                    deviceBytes += queued;
                    queuedTotal += queued;
                    System.arraycopy(pending, queued, pending, 0, pendingSize - queued);
                    pendingSize -= queued;
                }
            }
        }
        cut = limit >= 0 && queuedTotal >= limit;
        if (cut) {
            // Whatever is left of the chunk that crossed the pass end belongs to the next pass.
            pendingSize = 0;
        }

        if (channel.queuedBuffers() > 0 && !channel.playing()) {
            channel.play();
            everPlayed = true;
        }

        boolean drained = pendingSize == 0 && channel.queuedBuffers() == 0
                && (cut || ringBuffer.available() == 0);
        if (drained && (inputFinished || cut || (atPassEnd && !looping))) {
            ended = true;
        }
    }

    public void finishInput() {
        inputFinished = true;
        ringBuffer.close();
        synchronized (ringBuffer) {
            // A feeder waiting at a pass end has to see that the stream is over.
            ringBuffer.notifyAll();
        }
    }

    public void pause() {
        if (closed) {
            return;
        }
        paused = true;
        channel.pause();
    }

    public void resume() {
        if (closed) {
            return;
        }
        paused = false;
        channel.play();
        everPlayed = true;
    }

    public boolean isPaused() {
        return paused;
    }

    /**
     * Looping follows what is being played, not how far the decoder has read. The feeder never starts a pass the
     * audio thread has not asked for: with looping off it stops at the end of a pass and waits there, so the
     * stream ends once that pass has been played and can still be looped if looping is turned back on first.
     * Turning looping off while later passes are already buffered queues nothing beyond the end of the pass
     * that is playing, and cuts back what the device already holds. A pass that ends beyond what the device
     * holds is fed from the read-ahead up to its end.
     */
    public void setLooping(boolean looping) {
        if (this.looping == looping) {
            return;
        }
        this.looping = looping;
        if (looping) {
            limit = -1;
            feederHeld = false;
            synchronized (ringBuffer) {
                // After the flags: a feeder that is waiting must find them already changed.
                ringBuffer.notifyAll();
            }
            return;
        }
        if (closed || ended || inputFinished || limit >= 0) {
            return;
        }
        if (ringBuffer.droppedBytes() != 0) {
            // Dropped audio is not part of the position the pass ends are counted in, so the end of the pass
            // cannot be located, and the feeder keeps no pass ends for it. End with what the device holds
            // instead of playing on through the read-ahead.
            limit = queuedTotal;
            feederHeld = true;
            return;
        }
        long playhead = playhead();
        Long passEnd = nextPassEndAfter(playhead);
        if (passEnd == null) {
            // The feeder is still inside the pass that is playing: it stops at the end of that pass by itself.
            return;
        }
        limit = passEnd;
        feederHeld = true;
        if (passEnd < queuedTotal) {
            splice(playhead, passEnd);
            if (queuedTotal < limit) {
                // The device would not take the rest of the pass back.
                limit = queuedTotal;
            }
        }
        // Otherwise the rest of the pass is still in the ring, and pump() queues it up to the limit.
    }

    public int feed(byte[] data, int offset, int length) {
        if (!(request.stream() instanceof RawPcmStream raw)) {
            throw new AudioException("Stream is not a raw PCM input");
        }
        return raw.write(data, offset, length);
    }

    public void seek(long frameIndex) {
        if (!(request.stream() instanceof DecodedStream decoded)) {
            throw new AudioException("Seeking is only supported for decoded streams");
        }
        try {
            synchronized (positionLock) {
                decoded.seekFrames(frameIndex);
                synchronized (ringBuffer) {
                    seekGeneration++;
                    writtenTotal = 0;
                    passEnds.clear();
                    atPassEnd = false;
                    feederHeld = false;
                    ringBuffer.clear();
                    ringBuffer.notifyAll();
                }
            }
            channel.flush();
            pendingSize = 0;
            queuedTotal = 0;
            deviceChunks.clear();
            deviceBytes = 0;
            limit = -1;
        } catch (IOException e) {
            throw new AudioException("Failed to seek stream", e);
        }
    }

    public boolean isEnded() {
        return ended;
    }

    /**
     * What the feeder thread ran into, or null. A failed session is not a finished one: it is stopped with
     * {@link top.outlands.harmonia.api.lifecycle.StopReason#FAILURE} and the cause is logged.
     */
    public Throwable failure() {
        return failure;
    }

    public long underruns() {
        return underruns;
    }

    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        synchronized (ringBuffer) {
            ringBuffer.notifyAll();
        }
        var currentFeeder = feeder;
        if (currentFeeder != null) {
            currentFeeder.interrupt();
        }
        if (request.stream() != null) {
            try {
                request.stream().close();
            } catch (RuntimeException ignored) {
                // Best-effort cleanup.
            }
        }
        ringBuffer.close();
        try {
            channel.stop();
        } finally {
            channel.close();
        }
    }

    /**
     * Where playback is, in the same byte positions the feeder counts in. A buffer that finished between two
     * updates is only known to the device, so the position is taken from the backend and never from the clock.
     */
    private long playhead() {
        int processed = channel.processedBuffers();
        for (int i = 0; i < processed; i++) {
            QueuedChunk chunk = deviceChunks.pollFirst();
            if (chunk == null) {
                break;
            }
            deviceBytes -= chunk.data.length;
        }
        QueuedChunk head = deviceChunks.peekFirst();
        long into = head == null ? 0 : Math.max(0, Math.min(channel.playedBytes(), head.data.length));
        return queuedTotal - deviceBytes + into - into % frameSize;
    }

    private void dropPassedPassEnds(long playhead) {
        synchronized (ringBuffer) {
            while (!passEnds.isEmpty() && passEnds.peekFirst() <= playhead) {
                passEnds.pollFirst();
            }
        }
    }

    /**
     * How many pass ends are being tracked. Package-private: the tests in this package assert that a feeder
     * which keeps looping cannot make this grow without bound.
     */
    int trackedPassEnds() {
        synchronized (ringBuffer) {
            return passEnds.size();
        }
    }

    private Long nextPassEndAfter(long playhead) {
        synchronized (ringBuffer) {
            for (Long passEnd : passEnds) {
                if (passEnd > playhead) {
                    return passEnd;
                }
            }
            return null;
        }
    }

    /**
     * Puts back on the device only the audio between the playhead and the end of the pass. The backend cannot
     * drop queued buffers on its own, so the device is stopped and fed from what this session queued.
     */
    private void splice(long playhead, long limit) {
        var kept = new ArrayList<>(deviceChunks);
        channel.flush();
        deviceChunks.clear();
        deviceBytes = 0;
        queuedTotal = playhead;
        for (QueuedChunk chunk : kept) {
            if (chunk.start >= limit) {
                break;
            }
            int from = (int) Math.max(0, playhead - chunk.start);
            int to = (int) Math.min(chunk.data.length, limit - chunk.start);
            if (to <= from) {
                continue;
            }
            byte[] data = from == 0 && to == chunk.data.length
                    ? chunk.data
                    : Arrays.copyOfRange(chunk.data, from, to);
            int queued = channel.queue(data, 0, data.length);
            if (queued <= 0) {
                break;
            }
            if (queued != data.length) {
                data = Arrays.copyOf(data, queued);
            }
            deviceChunks.addLast(new QueuedChunk(queuedTotal, data));
            deviceBytes += queued;
            queuedTotal += queued;
        }
        // Everything up to the pass end is on the device now; what the ring and the pending chunk still hold is
        // audio after it, or audio the device has just been given again.
        pendingSize = 0;
        synchronized (ringBuffer) {
            ringBuffer.clear();
        }
        if (!deviceChunks.isEmpty() && !paused) {
            channel.play();
            everPlayed = true;
        }
    }

    private void feedLoop() {
        DecodedStream decoded = request.stream() instanceof DecodedStream stream ? stream : null;
        int chunkSize = Math.min(8192, ringBuffer.capacity());
        byte[] chunk = new byte[chunkSize - chunkSize % frameSize];
        boolean hasData = false;
        try {
            while (!closed && !inputFinished) {
                long generation;
                synchronized (ringBuffer) {
                    while (feederHeld && !closed && !inputFinished) {
                        ringBuffer.wait();
                    }
                    generation = seekGeneration;
                }
                int read = request.stream().read(chunk, 0, chunk.length);
                boolean restart = false;
                synchronized (ringBuffer) {
                    if (generation != seekGeneration) {
                        // A seek moved the decoder while this chunk was being read.
                        continue;
                    }
                    if (read < 0) {
                        if (!hasData || decoded == null) {
                            finishInput();
                            break;
                        }
                        if (ringBuffer.droppedBytes() == 0) {
                            passEnds.addLast(writtenTotal);
                        } else {
                            // The ring threw audio away, so the positions the feeder counts no longer line up
                            // with the audio the audio thread will play; setLooping(false) checks for that itself
                            // and falls back to what the device holds. Records of passes that were dropped are of
                            // no use to anyone, and a feeder that goes on looping while playback stands still
                            // would pile them up without bound.
                            passEnds.clear();
                        }
                        atPassEnd = true;
                        while (generation == seekGeneration && !closed && !inputFinished && !looping) {
                            ringBuffer.wait();
                        }
                        atPassEnd = false;
                        if (closed || inputFinished) {
                            break;
                        }
                        restart = generation == seekGeneration;
                        if (!restart) {
                            continue;
                        }
                    } else if (read > 0) {
                        hasData = true;
                        if (ringBuffer.write(chunk, 0, read, request.streamingPolicy()) != read) {
                            finishInput();
                            break;
                        }
                        writtenTotal += read;
                    }
                }
                if (restart) {
                    // Outside the ring's monitor: a codec that re-opens its resource to loop must not hold up
                    // the audio thread, which takes that monitor for every read from the ring.
                    synchronized (positionLock) {
                        if (generation != seekGeneration) {
                            continue;
                        }
                        decoded.seekFrames(0);
                    }
                    hasData = false;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable e) {
            // Swallowing this used to make a decoder that cannot seek (or anything else that goes wrong in here)
            // look exactly like a stream that simply ended. Record it so the session stops as a failure.
            failure = e;
            LOGGER.log(System.Logger.Level.WARNING, "Stream feeder for " + handle + " failed", e);
            inputFinished = true;
            ringBuffer.close();
        }
    }

    private record QueuedChunk(long start, byte[] data) {
    }
}
