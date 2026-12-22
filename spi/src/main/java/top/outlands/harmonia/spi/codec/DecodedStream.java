package top.outlands.harmonia.spi.codec;

import top.outlands.harmonia.api.stream.PcmStream;

import java.io.IOException;
import java.io.InputStream;

public interface DecodedStream extends PcmStream {
    long lengthFrames();

    long positionFrames();

    void seekFrames(long frameIndex) throws IOException;
}
