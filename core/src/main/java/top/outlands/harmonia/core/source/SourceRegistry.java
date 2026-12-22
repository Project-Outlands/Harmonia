package top.outlands.harmonia.core.source;

import top.outlands.harmonia.api.audio.AudioSourceId;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SourceRegistry {
    private final Map<AudioSourceId, ManagedAudioSource> sources = new ConcurrentHashMap<>();

    public void register(ManagedAudioSource source) {
        sources.put(source.handle().sourceId(), source);
    }

    public ManagedAudioSource get(AudioSourceId id) {
        return sources.get(id);
    }

    public ManagedAudioSource remove(AudioSourceId id) {
        return sources.remove(id);
    }

    public Collection<ManagedAudioSource> values() {
        return List.copyOf(sources.values());
    }

    public void clear() {
        sources.clear();
    }

    public int size() {
        return sources.size();
    }
}
