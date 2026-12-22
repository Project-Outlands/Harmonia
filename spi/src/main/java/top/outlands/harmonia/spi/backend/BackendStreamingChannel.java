package top.outlands.harmonia.spi.backend;

public interface BackendStreamingChannel extends BackendChannel {
    int bufferSize();

    int bufferCount();

    int queuedBuffers();

    int queue(byte[] pcmData, int offset, int length);

    int processedBuffers();

    boolean hasUnderrun();

    void flush();
}
