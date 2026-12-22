package top.outlands.harmonia.core.lifecycle;

import top.outlands.harmonia.api.lifecycle.ContextGeneration;

import java.util.concurrent.atomic.AtomicLong;

public final class ContextGenerationManager {
    private final AtomicLong generation = new AtomicLong(ContextGeneration.initial().value());

    public ContextGeneration current() {
        return new ContextGeneration(generation.get());
    }

    public ContextGeneration next() {
        return new ContextGeneration(generation.incrementAndGet());
    }
}
