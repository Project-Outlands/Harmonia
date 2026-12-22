package top.outlands.harmonia.spi.backend;

public interface BackendDevice extends AutoCloseable {
    String name();

    @Override
    void close();
}
