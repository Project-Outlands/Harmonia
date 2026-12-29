package top.outlands.harmonia.api.lifecycle;

import top.outlands.harmonia.api.AudioEngineState;

public record AudioEngineSnapshot(
        AudioEngineState state,
        ContextGeneration generation,
        int activeSources,
        int queuedCommands,
        long completedCommands,
        long failedCommands,
        long droppedCommands
) {
}
