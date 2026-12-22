package top.outlands.harmonia.openal;

import org.lwjgl.openal.ALC10;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.spi.backend.BackendDevice;

import java.util.Objects;

public final class OpenALDevice implements BackendDevice {
    private final long pointer;
    private final OpenALBackend backend;
    private volatile boolean closed;

    OpenALDevice(long pointer, OpenALBackend backend) {
        this.pointer = pointer;
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    long pointer() {
        return pointer;
    }

    @Override
    public String name() {
        return ALC10.alcGetString(pointer, ALC10.ALC_DEFAULT_DEVICE_SPECIFIER);
    }

    void deviceClosed() {
        backend.deviceClosed();
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            if (!ALC10.alcCloseDevice(pointer)) {
                OpenALErrorChecker.checkAlc(pointer, "alcCloseDevice");
                throw new AudioException("alcCloseDevice returned false");
            }
        } finally {
            deviceClosed();
        }
    }
}
