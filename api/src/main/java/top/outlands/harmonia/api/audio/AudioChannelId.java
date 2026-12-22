package top.outlands.harmonia.api.audio;

public record AudioChannelId(long value) {
    public AudioChannelId {
        if (value < 0) {
            throw new IllegalArgumentException("channel id must be non-negative");
        }
    }
}
