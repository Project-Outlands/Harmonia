package top.outlands.harmonia.spi.backend;

public interface BackendStreamingChannel extends BackendChannel {
    int bufferSize();

    int bufferCount();

    int queuedBuffers();

    int queue(byte[] pcmData, int offset, int length);

    int processedBuffers();

    /**
     * How many bytes of the oldest queued buffer the device has already played, so that the caller can tell
     * where playback is inside the audio it queued. Returns 0 when the backend cannot tell; the caller then has
     * to treat the oldest buffer as unplayed. A backend that can answer should also report its queued buffers as
     * processed only once they have been played, as {@link #processedBuffers()} is what releases them.
     */
    default long playedBytes() {
        return 0;
    }

    boolean hasUnderrun();

    void flush();
}
