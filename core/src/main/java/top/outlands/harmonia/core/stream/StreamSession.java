package top.outlands.harmonia.core.stream;

import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.lifecycle.AudioEngineEvent;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.spi.backend.BackendStreamingChannel;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.IOException;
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
    private int pendingSize;
    private volatile boolean inputFinished;
    private volatile boolean closed;
    private volatile boolean ended;
    private volatile boolean everPlayed;
    private volatile boolean paused;
    private volatile boolean looping;
    private volatile Throwable failure;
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
        int frameSize = request.stream().format().bytesPerFrame();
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
        channel.processedBuffers();
        if (everPlayed && channel.hasUnderrun()) {
            underruns++;
            eventPublisher.accept(new AudioEngineEvent.StreamUnderrunEvent(handle, underruns));
        }

        if (pendingSize == 0 && ringBuffer.available() > 0) {
            int read = ringBuffer.read(pending, 0, pending.length);
            if (read > 0) {
                pendingSize = read;
            } else if (read < 0) {
                inputFinished = true;
            }
        }

        if (pendingSize > 0) {
            int queued = channel.queue(pending, 0, pendingSize);
            if (queued > 0) {
                System.arraycopy(pending, queued, pending, 0, pendingSize - queued);
                pendingSize -= queued;
            }
        }

        if (channel.queuedBuffers() > 0 && !channel.playing()) {
            channel.play();
            everPlayed = true;
        }

        if (inputFinished && ringBuffer.available() == 0 && pendingSize == 0 && channel.queuedBuffers() == 0) {
            ended = true;
        }
    }

    public void finishInput() {
        inputFinished = true;
        ringBuffer.close();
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
     * Looping is what the feeder does when it reaches the end of the file, so it has to follow the source's current
     * setting instead of the one the stream was started with. Turning it off lets the current pass finish and then
     * ends the stream; turning it on makes the feeder start over at the end of the pass it is in.
     */
    public void setLooping(boolean looping) {
        this.looping = looping;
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
            ringBuffer.clear();
            channel.flush();
            pendingSize = 0;
            inputFinished = false;
            decoded.seekFrames(frameIndex);
            if (feeder == null || !feeder.isAlive()) {
                start();
            }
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

    private void feedLoop() {
        int frameSize = request.stream().format().bytesPerFrame();
        int chunkSize = 8192 - 8192 % frameSize;
        byte[] chunk = new byte[chunkSize];
        try {
            while (!closed && !inputFinished) {
                int read = request.stream().read(chunk, 0, chunk.length);
                if (read < 0) {
                    if (looping && request.stream() instanceof DecodedStream decoded) {
                        decoded.seekFrames(0);
                        continue;
                    }
                    finishInput();
                    break;
                }
                if (read == 0) {
                    continue;
                }
                int written = ringBuffer.write(chunk, 0, read, request.streamingPolicy());
                if (written != read) {
                    finishInput();
                    break;
                }
            }
        } catch (Throwable e) {
            // Swallowing this used to make a decoder that cannot seek (or anything else that goes wrong in here)
            // look exactly like a stream that simply ended. Record it so the session stops as a failure.
            failure = e;
            LOGGER.log(System.Logger.Level.WARNING, "Stream feeder for " + handle + " failed", e);
            inputFinished = true;
            ringBuffer.close();
        }
    }
}
