package top.outlands.harmonia.spi.backend;

import top.outlands.harmonia.api.lifecycle.ContextGeneration;

public interface BackendContext extends AutoCloseable {
    ContextGeneration generation();

    void makeCurrent(Thread thread);

    boolean isCurrent();

    default void setListenerPosition(float x, float y, float z) {
    }

    default void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ) {
    }

    default void setListenerVelocity(float x, float y, float z) {
    }

    @Override
    void close();
}
