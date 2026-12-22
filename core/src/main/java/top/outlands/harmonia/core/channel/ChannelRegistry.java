package top.outlands.harmonia.core.channel;

import top.outlands.harmonia.api.audio.AudioChannelId;
import top.outlands.harmonia.spi.backend.BackendChannel;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ChannelRegistry {
    private final Map<AudioChannelId, BackendChannel> channels = new ConcurrentHashMap<>();

    public void register(AudioChannelId id, BackendChannel channel) {
        channels.put(id, channel);
    }

    public BackendChannel get(AudioChannelId id) {
        return channels.get(id);
    }

    public BackendChannel remove(AudioChannelId id) {
        return channels.remove(id);
    }

    public Collection<BackendChannel> values() {
        return List.copyOf(channels.values());
    }

    public void clear() {
        channels.clear();
    }

    public int size() {
        return channels.size();
    }
}
