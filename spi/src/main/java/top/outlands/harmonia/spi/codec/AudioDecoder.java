package top.outlands.harmonia.spi.codec;

import java.io.IOException;
import java.io.InputStream;

public interface AudioDecoder {
    DecodedStream decode(InputStream input) throws IOException;
}
