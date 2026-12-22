package top.outlands.harmonia.core.engine;

import top.outlands.harmonia.api.AudioEngine;

public final class AudioEngines {
    private AudioEngines() {
    }

    public static AudioEngine create(EngineConfig config) {
        return new DefaultAudioEngine(config);
    }
}
