package top.outlands.harmonia.spi.backend;

@FunctionalInterface
public interface AudioBackendProvider {
    AudioBackend create();
}
