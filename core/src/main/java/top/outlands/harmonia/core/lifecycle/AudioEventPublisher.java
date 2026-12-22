package top.outlands.harmonia.core.lifecycle;

import top.outlands.harmonia.api.lifecycle.AudioEngineEvent;
import top.outlands.harmonia.api.lifecycle.AudioEngineListener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class AudioEventPublisher {
    private static final Logger LOGGER = Logger.getLogger(AudioEventPublisher.class.getName());
    private final List<AudioEngineListener> listeners = new CopyOnWriteArrayList<>();

    public void addListener(AudioEngineListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(AudioEngineListener listener) {
        listeners.remove(listener);
    }

    public void publish(AudioEngineEvent event) {
        for (var listener : listeners) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING, "Audio engine listener failed", e);
            }
        }
    }
}
