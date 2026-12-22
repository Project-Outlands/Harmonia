package top.outlands.harmonia.spi.backend;

import top.outlands.harmonia.api.lifecycle.ContextGeneration;

public interface BackendContext extends AutoCloseable {
    ContextGeneration generation();

    void makeCurrent(Thread thread);

    boolean isCurrent();

    @Override
    void close();
}
