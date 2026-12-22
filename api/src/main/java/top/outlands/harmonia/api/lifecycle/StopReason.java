package top.outlands.harmonia.api.lifecycle;

public enum StopReason {
    USER_REQUESTED,
    RELOAD,
    SUSPEND,
    CONTEXT_RECREATED,
    ENGINE_CLOSED,
    PLAYBACK_ENDED,
    FAILURE
}
