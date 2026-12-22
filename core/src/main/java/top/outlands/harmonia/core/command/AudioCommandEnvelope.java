package top.outlands.harmonia.core.command;

import java.util.concurrent.CompletableFuture;

public record AudioCommandEnvelope(AudioCommand command, CompletableFuture<Void> completion) {
    public AudioCommandEnvelope {
        if (command == null) {
            throw new IllegalArgumentException("command must not be null");
        }
        if (completion == null) {
            throw new IllegalArgumentException("completion must not be null");
        }
    }
}
