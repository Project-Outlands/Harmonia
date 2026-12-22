package paulscode.sound;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

final class SynchronizedSourceMap extends java.util.HashMap<String, Source> {
    @Override
    public synchronized Source put(String key, Source value) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.put(key, value);
        }
    }

    @Override
    public synchronized Source get(Object key) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.get(key);
        }
    }

    @Override
    public synchronized Source remove(Object key) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.remove(key);
        }
    }

    @Override
    public synchronized void putAll(Map<? extends String, ? extends Source> values) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            super.putAll(values);
        }
    }

    @Override
    public synchronized void clear() {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            super.clear();
        }
    }

    @Override
    public synchronized boolean containsKey(Object key) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.containsKey(key);
        }
    }

    @Override
    public synchronized boolean containsValue(Object value) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.containsValue(value);
        }
    }

    @Override
    public synchronized int size() {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.size();
        }
    }

    @Override
    public synchronized boolean isEmpty() {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.isEmpty();
        }
    }

    @Override
    public synchronized Collection<Source> values() {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.values();
        }
    }

    @Override
    public synchronized Set<String> keySet() {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.keySet();
        }
    }

    @Override
    public synchronized Set<Entry<String, Source>> entrySet() {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            return super.entrySet();
        }
    }
}
