package top.outlands.harmonia.api.audio;

public record AudioBufferId(long value) {
    public AudioBufferId {
        if (value < 0) {
            throw new IllegalArgumentException("buffer id must be non-negative");
        }
    }
}
