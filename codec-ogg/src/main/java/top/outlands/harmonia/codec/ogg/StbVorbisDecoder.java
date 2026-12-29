package top.outlands.harmonia.codec.ogg;

import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryUtil;
import top.outlands.harmonia.api.format.PcmEncoding;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.codec.CodecException;
import top.outlands.harmonia.spi.codec.AudioDecoder;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class StbVorbisDecoder implements AudioDecoder {
    @Override
    public DecodedStream decode(InputStream input) throws IOException {
        byte[] bytes = input.readAllBytes();
        if (bytes.length == 0) {
            throw new CodecException("Empty Ogg Vorbis stream");
        }

        ByteBuffer encodedData = MemoryUtil.memAlloc(bytes.length);
        // malloc() pairs with Struct.free(); create() wraps a JVM-direct ByteBuffer and must not be freed with jemalloc.
        STBVorbisInfo info = STBVorbisInfo.malloc();
        long decoder = 0L;
        try {
            encodedData.put(bytes).flip();
            int[] error = new int[1];
            decoder = STBVorbis.stb_vorbis_open_memory(encodedData, error, null);
            if (decoder == 0L) {
                throw new CodecException("STBVorbis failed to open stream (error " + error[0] + ")");
            }
            STBVorbis.stb_vorbis_get_info(decoder, info);
            var format = new PcmFormat(
                    info.sample_rate(),
                    info.channels(),
                    16,
                    ByteOrder.nativeOrder(),
                    true,
                    PcmEncoding.PCM_SIGNED
            );
            return new StbVorbisDecodedStream(decoder, info, encodedData, format);
        } catch (RuntimeException | Error e) {
            if (decoder != 0L) {
                STBVorbis.stb_vorbis_close(decoder);
            }
            info.free();
            MemoryUtil.memFree(encodedData);
            throw e;
        }
    }
}
