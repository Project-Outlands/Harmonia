package top.outlands.harmonia.legacy.codec;

import paulscode.sound.ICodec;
import paulscode.sound.SoundBuffer;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.legacy.LegacyFormats;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.IOException;
import java.util.Arrays;

public final class LegacyCodecAdapter {
    private LegacyCodecAdapter() {
    }

    public static DecodedStream open(ICodec codec, java.net.URL url) throws IOException {
        if (codec == null) {
            throw new IOException("No legacy codec available for " + url);
        }
        codec.reverseByteOrder(false);
        if (!codec.initialize(url)) {
            throw new IOException("Legacy codec failed to initialize for " + url);
        }
        return new ICodecDecodedStream(codec);
    }

    private static final class ICodecDecodedStream implements DecodedStream {
        private final ICodec codec;
        private final PcmFormat format;
        private byte[] pending = new byte[0];
        private long positionFrames;
        private boolean open = true;

        private ICodecDecodedStream(ICodec codec) {
            this.codec = codec;
            this.format = LegacyFormats.toPcmFormat(codec.getAudioFormat());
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
            if (pending.length == 0) {
                if (codec.endOfStream()) {
                    return -1;
                }
                SoundBuffer buffer = codec.read();
                if (buffer == null || buffer.audioData == null) {
                    return -1;
                }
                pending = buffer.audioData;
            }
            int count = Math.min(length, pending.length);
            System.arraycopy(pending, 0, target, offset, count);
            pending = Arrays.copyOfRange(pending, count, pending.length);
            positionFrames += count / format.bytesPerFrame();
            return count;
        }

        @Override
        public long lengthFrames() {
            return -1;
        }

        @Override
        public synchronized long positionFrames() {
            return positionFrames;
        }

        @Override
        public void seekFrames(long frameIndex) {
            throw new UnsupportedOperationException("Legacy codec streams do not support seeking");
        }

        @Override
        public synchronized boolean isOpen() {
            return open;
        }

        @Override
        public synchronized void close() {
            if (open) {
                open = false;
                codec.cleanup();
                pending = new byte[0];
            }
        }
    }
}
