package top.outlands.harmonia.api.lifecycle;

import top.outlands.harmonia.api.AudioEngineState;
import top.outlands.harmonia.api.playback.PlaybackHandle;

public sealed interface AudioEngineEvent permits
        AudioEngineEvent.ContextRecreatedEvent,
        AudioEngineEvent.EngineStateChangedEvent,
        AudioEngineEvent.PlaybackStartedEvent,
        AudioEngineEvent.PlaybackStoppedEvent,
        AudioEngineEvent.StreamUnderrunEvent {

    record ContextRecreatedEvent(ContextGeneration generation) implements AudioEngineEvent {
    }

    record EngineStateChangedEvent(AudioEngineState previous, AudioEngineState current) implements AudioEngineEvent {
    }

    record PlaybackStartedEvent(PlaybackHandle handle) implements AudioEngineEvent {
    }

    record PlaybackStoppedEvent(PlaybackHandle handle, StopReason reason) implements AudioEngineEvent {
    }

    record StreamUnderrunEvent(PlaybackHandle handle, long count) implements AudioEngineEvent {
    }
}
