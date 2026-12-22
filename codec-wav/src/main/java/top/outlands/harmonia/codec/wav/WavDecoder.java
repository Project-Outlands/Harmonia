package top.outlands.harmonia.codec.wav;

import top.outlands.harmonia.codec.CodecException;
import top.outlands.harmonia.spi.codec.AudioDecoder;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class WavDecoder implements AudioDecoder {
    @Override
    public DecodedStream decode(InputStream input) throws IOException {
        byte[] bytes = input.readAllBytes();
        if (bytes.length < 12) {
            throw new CodecException("WAV file is too short");
        }

        String container = ascii(bytes, 0, 4);
        ByteOrder order = switch (container) {
            case "RIFF" -> ByteOrder.LITTLE_ENDIAN;
            case "RIFX" -> ByteOrder.BIG_ENDIAN;
            default -> throw new CodecException("Unsupported WAV container: " + container);
        };
        if (!"WAVE".equals(ascii(bytes, 8, 4))) {
            throw new CodecException("Not a WAVE file");
        }

        List<byte[]> dataChunks = new ArrayList<>();
        FormatInfo formatInfo = null;
        int offset = 12;
        while (offset + 8 <= bytes.length) {
            String chunkId = ascii(bytes, offset, 4);
            int chunkSize = readInt(bytes, offset + 4, order);
            if (chunkSize < 0) {
                throw new CodecException("Negative WAV chunk size for " + chunkId);
            }
            long dataStart = (long) offset + 8L;
            long dataEnd = dataStart + chunkSize;
            if (dataEnd > bytes.length) {
                throw new CodecException("Truncated WAV chunk " + chunkId);
            }

            if ("fmt ".equals(chunkId) && formatInfo == null) {
                formatInfo = parseFormat(bytes, (int) dataStart, chunkSize, order);
            } else if ("data".equals(chunkId)) {
                dataChunks.add(java.util.Arrays.copyOfRange(bytes, (int) dataStart, (int) dataEnd));
            }

            long next = dataEnd + (chunkSize & 1L);
            if (next <= offset || next > Integer.MAX_VALUE) {
                throw new CodecException("Invalid WAV chunk offset");
            }
            offset = (int) next;
        }

        if (formatInfo == null) {
            throw new CodecException("WAV file has no fmt chunk");
        }
        if (dataChunks.isEmpty()) {
            throw new CodecException("WAV file has no data chunk");
        }

        var output = new ByteArrayOutputStream();
        for (byte[] chunk : dataChunks) {
            output.write(chunk);
        }
        byte[] pcm = output.toByteArray();
        var format = new top.outlands.harmonia.api.format.PcmFormat(
                formatInfo.sampleRate,
                formatInfo.channels,
                formatInfo.bitsPerSample,
                order,
                formatInfo.encoding != top.outlands.harmonia.api.format.PcmEncoding.PCM_UNSIGNED,
                formatInfo.encoding
        );
        if (pcm.length % format.bytesPerFrame() != 0) {
            throw new CodecException("WAV data does not contain complete PCM frames");
        }
        return new WavDecodedStream(pcm, format);
    }

    private static FormatInfo parseFormat(byte[] bytes, int start, int size, ByteOrder order) {
        if (size < 16) {
            throw new CodecException("WAV fmt chunk is too short");
        }
        int formatTag = Short.toUnsignedInt(readShort(bytes, start, order));
        int channels = Short.toUnsignedInt(readShort(bytes, start + 2, order));
        int sampleRate = readInt(bytes, start + 4, order);
        int bitsPerSample = Short.toUnsignedInt(readShort(bytes, start + 14, order));

        if (formatTag == 0xFFFE) {
            if (size < 40) {
                throw new CodecException("WAVE_FORMAT_EXTENSIBLE fmt chunk is too short");
            }
            formatTag = Short.toUnsignedInt(readShort(bytes, start + 24, order));
        }

        var encoding = switch (formatTag) {
            case 1 -> bitsPerSample == 8
                    ? top.outlands.harmonia.api.format.PcmEncoding.PCM_UNSIGNED
                    : top.outlands.harmonia.api.format.PcmEncoding.PCM_SIGNED;
            case 3 -> top.outlands.harmonia.api.format.PcmEncoding.IEEE_FLOAT;
            default -> throw new CodecException("Unsupported WAV format tag: " + formatTag);
        };
        if (channels <= 0 || sampleRate <= 0) {
            throw new CodecException("Invalid WAV format values");
        }
        return new FormatInfo(channels, sampleRate, bitsPerSample, encoding);
    }

    private static String ascii(byte[] bytes, int offset, int length) {
        return new String(bytes, offset, length, StandardCharsets.US_ASCII);
    }

    private static int readInt(byte[] bytes, int offset, ByteOrder order) {
        return ByteBuffer.wrap(bytes, offset, 4).order(order).getInt();
    }

    private static short readShort(byte[] bytes, int offset, ByteOrder order) {
        return ByteBuffer.wrap(bytes, offset, 2).order(order).getShort();
    }

    private record FormatInfo(int channels, int sampleRate, int bitsPerSample,
                              top.outlands.harmonia.api.format.PcmEncoding encoding) {
    }
}
