package top.outlands.harmonia.core.buffer;

import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.resource.AudioResourceKey;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class BufferCache {
    private final int maxEntries;
    private final long maxBytes;
    private final LinkedHashMap<AudioResourceKey, AudioBuffer> cache =
            new LinkedHashMap<>(16, 0.75F, true);
    private long bytes;

    public BufferCache(int maxEntries, long maxBytes) {
        if (maxEntries <= 0 || maxBytes <= 0) {
            throw new IllegalArgumentException("cache limits must be positive");
        }
        this.maxEntries = maxEntries;
        this.maxBytes = maxBytes;
    }

    public synchronized AudioBuffer getOrCreate(AudioResourceKey key, Supplier<AudioBuffer> loader) {
        AudioBuffer cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        AudioBuffer loaded = loader.get();
        if (loaded.data().length > maxBytes) {
            return loaded;
        }
        cache.put(key, loaded);
        bytes += loaded.data().length;
        evictIfNeeded();
        return loaded;
    }

    public synchronized void clear() {
        cache.clear();
        bytes = 0;
    }

    public synchronized int size() {
        return cache.size();
    }

    public synchronized long bytes() {
        return bytes;
    }

    private void evictIfNeeded() {
        var iterator = cache.entrySet().iterator();
        while (iterator.hasNext() && (cache.size() > maxEntries || bytes > maxBytes)) {
            var entry = iterator.next();
            bytes -= entry.getValue().data().length;
            iterator.remove();
        }
    }
}
