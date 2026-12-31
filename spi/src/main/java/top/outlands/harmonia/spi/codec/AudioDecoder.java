package top.outlands.harmonia.spi.codec;

import java.io.IOException;
import java.io.InputStream;

public interface AudioDecoder {
    /**
     * Decodes {@code input} into a PCM stream.
     *
     * <p>A decoder reads everything it needs before it returns and keeps no reference to {@code input}: the caller
     * closes the stream as soon as this method returns, whether it succeeded or not, so a decoder that held on to
     * it would be reading from a closed stream. The decoder must not close {@code input} itself.
     *
     * @param input the encoded audio, owned by the caller
     * @return the decoded PCM, which the caller closes
     */
    DecodedStream decode(InputStream input) throws IOException;
}
