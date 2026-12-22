package top.outlands.harmonia.api.audio;

public record AudioSourceId(long value) {
    public AudioSourceId {
        if (value < 0) {
            throw new IllegalArgumentException("source id must be non-negative");
        }
    }
}
