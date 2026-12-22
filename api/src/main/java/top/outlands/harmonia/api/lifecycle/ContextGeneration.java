package top.outlands.harmonia.api.lifecycle;

public record ContextGeneration(long value) {
    public ContextGeneration {
        if (value < 0) {
            throw new IllegalArgumentException("generation must be non-negative");
        }
    }

    public static ContextGeneration initial() {
        return new ContextGeneration(1);
    }

    public ContextGeneration next() {
        return new ContextGeneration(value + 1);
    }

    public boolean isAtLeast(ContextGeneration other) {
        return value >= other.value;
    }
}
