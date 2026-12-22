package top.outlands.harmonia.legacy;

import top.outlands.harmonia.api.format.PcmEncoding;
import top.outlands.harmonia.api.format.PcmFormat;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteOrder;

public final class LegacyFormats {
    private LegacyFormats() {
    }

    public static PcmFormat toPcmFormat(AudioFormat format) {
        boolean signed = format.getEncoding() == AudioFormat.Encoding.PCM_SIGNED;
        boolean floating = format.getEncoding() == AudioFormat.Encoding.PCM_FLOAT;
        return new PcmFormat(
                Math.round(format.getSampleRate()),
                format.getChannels(),
                format.getSampleSizeInBits(),
                format.isBigEndian() ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN,
                signed,
                floating ? PcmEncoding.IEEE_FLOAT : (signed ? PcmEncoding.PCM_SIGNED : PcmEncoding.PCM_UNSIGNED)
        );
    }

    public static AudioFormat toAudioFormat(PcmFormat format) {
        AudioFormat.Encoding encoding = switch (format.encoding()) {
            case PCM_SIGNED -> AudioFormat.Encoding.PCM_SIGNED;
            case PCM_UNSIGNED -> AudioFormat.Encoding.PCM_UNSIGNED;
            case IEEE_FLOAT -> AudioFormat.Encoding.PCM_FLOAT;
        };
        return new AudioFormat(
                format.sampleRate(),
                format.bitsPerSample(),
                format.channels(),
                format.encoding() != PcmEncoding.PCM_UNSIGNED,
                format.byteOrder() == ByteOrder.BIG_ENDIAN
        );
    }
}
