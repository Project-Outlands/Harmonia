package paulscode.sound;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

final class SynchronizedSourceMap extends java.util.HashMap<String, Source> {
    @Override
    public synchronized Source put(String key, Source value) {
        return super.put(key, value);
    }

    @Override
    public synchronized Source get(Object key) {
        return super.get(key);
    }

    @Override
    public synchronized Source remove(Object key) {
        return super.remove(key);
    }

    @Override
    public synchronized void putAll(Map<? extends String, ? extends Source> values) {
        super.putAll(values);
    }

    @Override
    public synchronized void clear() {
        super.clear();
    }

    @Override
    public synchronized boolean containsKey(Object key) {
        return super.containsKey(key);
    }

    @Override
    public synchronized boolean containsValue(Object value) {
        return super.containsValue(value);
    }

    @Override
    public synchronized int size() {
        return super.size();
    }

    @Override
    public synchronized boolean isEmpty() {
        return super.isEmpty();
    }

    @Override
    public synchronized Collection<Source> values() {
        return super.values();
    }

    @Override
    public synchronized Set<String> keySet() {
        return super.keySet();
    }

    @Override
    public synchronized Set<Entry<String, Source>> entrySet() {
        return super.entrySet();
    }
}
