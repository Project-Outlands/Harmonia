package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL10;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.format.PcmEncoding;
import top.outlands.harmonia.api.format.PcmFormat;

import java.nio.ByteBuffer;
import java.util.Arrays;

final class OpenALPcm {
    private OpenALPcm() {
    }

    static int alFormat(PcmFormat format) {
        if (format.channels() == 1) {
            return format.bitsPerSample() == 8 && format.encoding() != PcmEncoding.IEEE_FLOAT
                    ? AL10.AL_FORMAT_MONO8
                    : AL10.AL_FORMAT_MONO16;
        }
        if (format.channels() == 2) {
            return format.bitsPerSample() == 8 && format.encoding() != PcmEncoding.IEEE_FLOAT
                    ? AL10.AL_FORMAT_STEREO8
                    : AL10.AL_FORMAT_STEREO16;
        }
        throw new AudioException("OpenAL Phase 2 supports only mono or stereo PCM");
    }

    static void upload(int bufferId, AudioBuffer audio) {
        upload(bufferId, audio.data(), audio.format());
    }

    static void upload(int bufferId, byte[] data, PcmFormat format) {
        int alFormat = alFormat(format);
        if (format.bitsPerSample() == 8 && format.encoding() != PcmEncoding.IEEE_FLOAT) {
            if (format.signed()) {
                data = Arrays.copyOf(data, data.length);
                for (int i = 0; i < data.length; i++) {
                    data[i] ^= (byte) 0x80;
                }
            }
            AL10.alBufferData(bufferId, alFormat, ByteBuffer.wrap(data), format.sampleRate());
        } else if (format.bitsPerSample() == 16 && format.encoding() != PcmEncoding.IEEE_FLOAT) {
            short[] samples = new short[data.length / 2];
            ByteBuffer.wrap(data).order(format.byteOrder()).asShortBuffer().get(samples);
            AL10.alBufferData(bufferId, alFormat, samples, format.sampleRate());
        } else {
            short[] samples = convertTo16Bit(data, format);
            AL10.alBufferData(bufferId, alFormat, samples, format.sampleRate());
        }
        OpenALErrorChecker.checkAl("alBufferData");
    }

    private static short[] convertTo16Bit(byte[] data, PcmFormat format) {
        int bytesPerSample = format.bytesPerSample();
        int sampleCount = data.length / bytesPerSample;
        short[] output = new short[sampleCount];
        ByteBuffer buffer = ByteBuffer.wrap(data).order(format.byteOrder());
        for (int i = 0; i < sampleCount; i++) {
            output[i] = switch (format.encoding()) {
                case PCM_SIGNED -> switch (bytesPerSample) {
                    case 3 -> (short) (read24Bit(buffer) >> 8);
                    case 4 -> (short) (buffer.getInt() >> 16);
                    default -> throw new AudioException("Unsupported signed PCM depth: " + format.bitsPerSample());
                };
                case PCM_UNSIGNED -> switch (bytesPerSample) {
                    case 1 -> (short) ((Short.toUnsignedInt(buffer.get()) - 128) << 8);
                    default -> throw new AudioException("Unsupported unsigned PCM depth: " + format.bitsPerSample());
                };
                case IEEE_FLOAT -> format.bitsPerSample() == 32
                        ? floatToShort(buffer.getFloat())
                        : floatToShort(buffer.getDouble());
            };
        }
        return output;
    }

    private static int read24Bit(ByteBuffer buffer) {
        int value;
        if (buffer.order() == java.nio.ByteOrder.LITTLE_ENDIAN) {
            value = (buffer.get() & 0xFF)
                    | ((buffer.get() & 0xFF) << 8)
                    | ((buffer.get() & 0xFF) << 16);
        } else {
            value = ((buffer.get() & 0xFF) << 16)
                    | ((buffer.get() & 0xFF) << 8)
                    | (buffer.get() & 0xFF);
        }
        return (value << 8) >> 8;
    }

    private static short floatToShort(float value) {
        return floatToShort((double) value);
    }

    private static short floatToShort(double value) {
        if (Double.isNaN(value)) {
            return 0;
        }
        double clamped = Math.max(-1.0D, Math.min(1.0D, value));
        return (short) Math.round(clamped * 32_767.0D);
    }
}
