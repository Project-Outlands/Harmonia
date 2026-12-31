package top.outlands.harmonia.api.lifecycle;

public enum StopReason {
    USER_REQUESTED,
    RELOAD,
    SUSPEND,
    CONTEXT_RECREATED,
    ENGINE_CLOSED,
    PLAYBACK_ENDED,
    FAILURE,
    /** The channel pool was full: this source was stopped to make room, or it was the one that was not started. */
    CHANNEL_LIMIT
}
