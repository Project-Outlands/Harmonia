package top.outlands.harmonia.legacy.codec;

import paulscode.sound.ICodec;
import paulscode.sound.SoundSystemConfig;

public final class LegacyCodecRegistry {
    private LegacyCodecRegistry() {
    }

    public static ICodec find(String filename) {
        return SoundSystemConfig.getCodec(filename);
    }
}
