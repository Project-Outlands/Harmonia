package top.outlands.harmonia.codec.ogg;

import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryUtil;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.format.PcmEncoding;
import top.outlands.harmonia.codec.CodecException;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

public final class StbVorbisDecodedStream implements DecodedStream {
    private final long decoder;
    private final STBVorbisInfo info;
    private final ByteBuffer encodedData;
    private final PcmFormat format;
    private final long lengthFrames;
    private long positionFrames;
    private boolean open = true;

    public StbVorbisDecodedStream(long decoder, STBVorbisInfo info, ByteBuffer encodedData, PcmFormat format) {
        this.decoder = decoder;
        this.info = Objects.requireNonNull(info, "info");
        this.encodedData = Objects.requireNonNull(encodedData, "encodedData");
        this.format = Objects.requireNonNull(format, "format");
        this.lengthFrames = STBVorbis.stb_vorbis_stream_length_in_samples(decoder);
        if (this.lengthFrames < 0) {
            close();
            throw new CodecException("STBVorbis returned an invalid stream length");
        }
    }

    @Override
    public PcmFormat format() {
        return format;
    }

    @Override
    public synchronized int read(byte[] target, int offset, int length) {
        if (!open) {
            return -1;
        }
        if (positionFrames >= lengthFrames || length <= 0) {
            return -1;
        }
        int framesToRead = (int) Math.min(length / format.bytesPerFrame(), lengthFrames - positionFrames);
        if (framesToRead <= 0) {
            return -1;
        }
        short[] samples = new short[framesToRead * format.channels()];
        int framesRead = STBVorbis.stb_vorbis_get_samples_short_interleaved(
                decoder,
                format.channels(),
                samples
        );
        if (framesRead <= 0) {
            return -1;
        }
        int sampleCount = framesRead * format.channels();
        ByteBuffer pcmBuffer = ByteBuffer.allocate(sampleCount * 2).order(format.byteOrder());
        pcmBuffer.asShortBuffer().put(samples, 0, sampleCount);
        byte[] pcm = pcmBuffer.array();
        int count = Math.min(length, pcm.length);
        System.arraycopy(pcm, 0, target, offset, count);
        positionFrames += framesRead;
        return count;
    }

    @Override
    public synchronized long lengthFrames() {
        return lengthFrames;
    }

    @Override
    public synchronized long positionFrames() {
        return positionFrames;
    }

    @Override
    public synchronized void seekFrames(long frameIndex) throws IOException {
        if (frameIndex < 0 || frameIndex > lengthFrames) {
            throw new IOException("Frame index out of range: " + frameIndex);
        }
        if (!STBVorbis.stb_vorbis_seek(decoder, Math.toIntExact(frameIndex))) {
            throw new IOException("STBVorbis seek failed for frame " + frameIndex);
        }
        positionFrames = frameIndex;
    }

    @Override
    public synchronized boolean isOpen() {
        return open;
    }

    @Override
    public synchronized void close() {
        if (!open) {
            return;
        }
        open = false;
        try {
            STBVorbis.stb_vorbis_close(decoder);
        } finally {
            info.free();
            MemoryUtil.memFree(encodedData);
        }
    }
}
