package top.outlands.harmonia.testkit;

import top.outlands.harmonia.spi.backend.AudioBackend;
import top.outlands.harmonia.spi.backend.AudioBackendProvider;

public final class DummyBackendProvider implements AudioBackendProvider {
    @Override
    public AudioBackend create() {
        return new DummyAudioBackend();
    }
}
