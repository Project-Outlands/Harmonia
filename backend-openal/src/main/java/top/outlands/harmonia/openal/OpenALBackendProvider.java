package top.outlands.harmonia.openal;

import top.outlands.harmonia.spi.backend.AudioBackend;
import top.outlands.harmonia.spi.backend.AudioBackendProvider;

public final class OpenALBackendProvider implements AudioBackendProvider {
    @Override
    public AudioBackend create() {
        return new OpenALBackend();
    }
}
