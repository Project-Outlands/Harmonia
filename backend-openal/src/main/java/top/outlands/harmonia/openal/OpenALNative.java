package top.outlands.harmonia.openal;

import org.lwjgl.openal.ALC;

import java.util.concurrent.atomic.AtomicInteger;

final class OpenALNative {
    private static final AtomicInteger REFERENCES = new AtomicInteger();
    private static boolean ownedByHarmonia;

    private OpenALNative() {
    }

    static synchronized void acquire() {
        if (REFERENCES.getAndIncrement() == 0) {
            try {
                ALC.create();
                ownedByHarmonia = true;
            } catch (IllegalStateException alreadyCreated) {
                if (!"ALC has already been created.".equals(alreadyCreated.getMessage())) {
                    REFERENCES.decrementAndGet();
                    throw alreadyCreated;
                }
                // A host launcher or another backend may have initialized ALC first.
                ownedByHarmonia = false;
            }
        }
    }

    static synchronized void release() {
        int remaining = REFERENCES.decrementAndGet();
        if (remaining < 0) {
            REFERENCES.incrementAndGet();
            throw new IllegalStateException("Unbalanced OpenAL native release");
        }
        if (remaining == 0 && ownedByHarmonia) {
            ALC.destroy();
            ownedByHarmonia = false;
        }
    }
}
