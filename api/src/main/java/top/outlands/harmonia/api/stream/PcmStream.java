package top.outlands.harmonia.api.stream;

import top.outlands.harmonia.api.format.PcmFormat;

public interface PcmStream extends AutoCloseable {
    PcmFormat format();

    int read(byte[] target, int offset, int length);

    boolean isOpen();

    @Override
    void close();
}
