package top.outlands.harmonia.legacy.codec;

import paulscode.sound.ICodec;
import paulscode.sound.SoundBuffer;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.legacy.LegacyFormats;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.IOException;
import java.net.URL;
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
        return new ICodecDecodedStream(codec, url);
    }

    private static final class ICodecDecodedStream implements DecodedStream {
        private final ICodec codec;
        private final URL url;
        private final PcmFormat format;
        private byte[] pending = new byte[0];
        private long positionFrames;
        private boolean open = true;

        private ICodecDecodedStream(ICodec codec, URL url) {
            this.codec = codec;
            this.url = url;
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

        /**
         * A Paulscode codec can only be read forwards, so a seek re-opens the resource and skips to the frame.
         * That is what looping needs: the decoder is asked to go back to frame 0 when a pass ends.
         */
        @Override
        public synchronized void seekFrames(long frameIndex) throws IOException {
            if (!open) {
                throw new IOException("Legacy codec stream is closed");
            }
            if (frameIndex < 0) {
                throw new IOException("Frame index out of range: " + frameIndex);
            }
            codec.cleanup();
            if (!codec.initialize(url)) {
                throw new IOException("Legacy codec failed to re-open " + url);
            }
            pending = new byte[0];
            positionFrames = 0;

            int frameSize = format.bytesPerFrame();
            byte[] scratch = new byte[8192 - 8192 % frameSize];
            long framesToSkip = frameIndex;
            while (framesToSkip > 0) {
                int wanted = (int) Math.min(scratch.length / frameSize, framesToSkip) * frameSize;
                int read = read(scratch, 0, wanted);
                if (read <= 0) {
                    break;
                }
                framesToSkip -= read / frameSize;
            }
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
