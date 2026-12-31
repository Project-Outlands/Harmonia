package top.outlands.harmonia.core.stream;

import top.outlands.harmonia.api.lifecycle.AudioEngineEvent;
import top.outlands.harmonia.api.lifecycle.StopReason;
import top.outlands.harmonia.api.playback.PlaybackHandle;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class StreamSessionManager {
    private final Map<PlaybackHandle, StreamSession> sessions = new ConcurrentHashMap<>();
    private final Consumer<AudioEngineEvent> eventPublisher;
    private final BiConsumer<PlaybackHandle, StopReason> endHandler;

    public StreamSessionManager(
            Consumer<AudioEngineEvent> eventPublisher,
            BiConsumer<PlaybackHandle, StopReason> endHandler
    ) {
        this.eventPublisher = eventPublisher;
        this.endHandler = endHandler;
    }

    public void register(StreamSession session) {
        sessions.put(session.handle(), session);
    }

    public StreamSession get(PlaybackHandle handle) {
        return sessions.get(handle);
    }

    public StreamSession remove(PlaybackHandle handle) {
        var session = sessions.remove(handle);
        if (session != null) {
            session.close();
        }
        return session;
    }

    public void updateAll() {
        for (var session : sessions.values()) {
            session.pump();
            if (session.failure() != null) {
                // remove() closes the session: dropping it from the map alone would leave the decoder and the
                // channel open for the rest of the engine's life.
                remove(session.handle());
                endHandler.accept(session.handle(), StopReason.FAILURE);
            } else if (session.isEnded()) {
                remove(session.handle());
                endHandler.accept(session.handle(), StopReason.PLAYBACK_ENDED);
            }
        }
    }

    public void closeAll() {
        for (var handle : sessions.keySet()) {
            remove(handle);
        }
    }

    public int size() {
        return sessions.size();
    }
}
