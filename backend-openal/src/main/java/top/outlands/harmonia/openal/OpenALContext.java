package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.system.MemoryUtil;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.lifecycle.ContextGeneration;
import top.outlands.harmonia.spi.backend.BackendCapabilities;
import top.outlands.harmonia.spi.backend.BackendContext;

import java.util.Objects;

public final class OpenALContext implements BackendContext {
    private final long pointer;
    private final OpenALDevice device;
    private final ContextGeneration generation;
    private final OpenALBackend backend;
    private volatile ALCapabilitiesHolder capabilities;
    private volatile boolean closed;

    OpenALContext(long pointer, OpenALDevice device, ContextGeneration generation, OpenALBackend backend) {
        this.pointer = pointer;
        this.device = Objects.requireNonNull(device, "device");
        this.generation = Objects.requireNonNull(generation, "generation");
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    long pointer() {
        return pointer;
    }

    void initializeCapabilities(ALCapabilitiesHolder capabilities) {
        this.capabilities = Objects.requireNonNull(capabilities, "capabilities");
    }

    @Override
    public ContextGeneration generation() {
        return generation;
    }

    @Override
    public void makeCurrent(Thread thread) {
        if (closed) {
            throw new AudioException("OpenAL context is closed");
        }
        if (!ALC10.alcMakeContextCurrent(pointer)) {
            OpenALErrorChecker.checkAlc(device.pointer(), "alcMakeContextCurrent");
            throw new AudioException("alcMakeContextCurrent returned false");
        }
        var currentCapabilities = capabilities;
        if (currentCapabilities != null) {
            if (currentCapabilities.threadLocal()) {
                AL.setCurrentThread(currentCapabilities.al());
            } else {
                AL.setCurrentProcess(currentCapabilities.al());
            }
        }
    }

    @Override
    public boolean isCurrent() {
        return !closed && ALC10.alcGetCurrentContext() == pointer;
    }

    @Override
    public void setListenerPosition(float x, float y, float z) {
        requireCurrent();
        AL10.alListener3f(AL10.AL_POSITION, x, y, z);
        OpenALErrorChecker.checkAl("alListener3f(AL_POSITION)");
        // Panning uses the OpenAL listener; distance attenuation is computed from this position.
        backend.listener().setPosition(x, y, z);
    }

    @Override
    public void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ) {
        requireCurrent();
        AL10.alListenerfv(AL10.AL_ORIENTATION, new float[] {x, y, z, upX, upY, upZ});
        OpenALErrorChecker.checkAl("alListenerfv(AL_ORIENTATION)");
    }

    @Override
    public void setListenerVelocity(float x, float y, float z) {
        requireCurrent();
        AL10.alListener3f(AL10.AL_VELOCITY, x, y, z);
        OpenALErrorChecker.checkAl("alListener3f(AL_VELOCITY)");
    }

    void requireCurrent() {
        if (!isCurrent()) {
            throw new AudioException("OpenAL context is not current on thread " + Thread.currentThread().getName());
        }
    }

    BackendCapabilities capabilities() {
        var current = capabilities;
        if (current == null) {
            throw new AudioException("OpenAL capabilities are not initialized");
        }
        return current.backend();
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            if (ALC10.alcGetCurrentContext() == pointer) {
                ALC10.alcMakeContextCurrent(MemoryUtil.NULL);
                var current = capabilities;
                if (current != null) {
                    if (current.threadLocal()) {
                        AL.setCurrentThread(null);
                    } else {
                        AL.setCurrentProcess(null);
                    }
                }
            }
            ALC10.alcDestroyContext(pointer);
            OpenALErrorChecker.checkAlc(device.pointer(), "alcDestroyContext");
        } finally {
            backend.contextClosed();
        }
    }

    record ALCapabilitiesHolder(
            org.lwjgl.openal.ALCapabilities al,
            boolean threadLocal,
            BackendCapabilities backend
    ) {
    }
}
