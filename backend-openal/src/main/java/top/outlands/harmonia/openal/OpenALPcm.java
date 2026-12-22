package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL10;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.format.PcmFormat;

import java.nio.ByteBuffer;
import java.util.Arrays;

final class OpenALPcm {
    private OpenALPcm() {
    }

    static int alFormat(PcmFormat format) {
        if (format.channels() == 1) {
            return switch (format.bitsPerSample()) {
                case 8 -> AL10.AL_FORMAT_MONO8;
                case 16 -> AL10.AL_FORMAT_MONO16;
                default -> throw new AudioException("OpenAL Phase 2 supports only 8/16-bit PCM");
            };
        }
        if (format.channels() == 2) {
            return switch (format.bitsPerSample()) {
                case 8 -> AL10.AL_FORMAT_STEREO8;
                case 16 -> AL10.AL_FORMAT_STEREO16;
                default -> throw new AudioException("OpenAL Phase 2 supports only 8/16-bit PCM");
            };
        }
        throw new AudioException("OpenAL Phase 2 supports only mono or stereo PCM");
    }

    static void upload(int bufferId, AudioBuffer audio) {
        var format = audio.format();
        byte[] data = audio.data();
        int alFormat = alFormat(format);
        if (format.bitsPerSample() == 8) {
            if (format.signed()) {
                data = Arrays.copyOf(data, data.length);
                for (int i = 0; i < data.length; i++) {
                    data[i] ^= (byte) 0x80;
                }
            }
            AL10.alBufferData(bufferId, alFormat, ByteBuffer.wrap(data), format.sampleRate());
        } else {
            short[] samples = new short[data.length / 2];
            ByteBuffer.wrap(data).order(format.byteOrder()).asShortBuffer().get(samples);
            AL10.alBufferData(bufferId, alFormat, samples, format.sampleRate());
        }
        OpenALErrorChecker.checkAl("alBufferData");
    }
}
