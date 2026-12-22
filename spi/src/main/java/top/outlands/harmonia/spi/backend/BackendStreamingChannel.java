package top.outlands.harmonia.spi.backend;

public interface BackendStreamingChannel extends BackendChannel {
    int queue(byte[] pcmData);

    int processedBuffers();

    void flush();
}
