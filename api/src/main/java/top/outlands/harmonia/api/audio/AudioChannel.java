package top.outlands.harmonia.api.audio;

public interface AudioChannel {
    AudioChannelId id();

    PlaybackState state();

    float volume();

    float pitch();

    AudioPosition position();
}
