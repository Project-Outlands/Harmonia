package top.outlands.harmonia.core.scheduler;

import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.audio.AudioTask;
import top.outlands.harmonia.core.command.AudioCommand;
import top.outlands.harmonia.core.command.AudioCommandEnvelope;
import top.outlands.harmonia.core.command.AudioCommandQueue;

import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class AudioThreadExecutor implements AutoCloseable {
    private final AudioCommandQueue queue;
    private final int capacity;
    private final Thread thread;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicLong completedCommands = new AtomicLong();
    private final AtomicLong failedCommands = new AtomicLong();
    private final Consumer<AudioCommand> commandHandler;
    private final Consumer<Throwable> errorHandler;

    public AudioThreadExecutor(
            int capacity,
            Consumer<AudioCommand> commandHandler,
            Consumer<Throwable> errorHandler
    ) {
        if (commandHandler == null || errorHandler == null) {
            throw new IllegalArgumentException("commandHandler and errorHandler must not be null");
        }
        this.queue = new AudioCommandQueue(capacity);
        this.capacity = capacity;
        this.commandHandler = commandHandler;
        this.errorHandler = errorHandler;
        this.thread = new Thread(this::runLoop, "harmonia-audio-thread");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    public CompletableFuture<Void> submit(AudioCommand command) {
        if (!running.get()) {
            return CompletableFuture.failedFuture(new AudioException("Audio thread is closed"));
        }
        var completion = new CompletableFuture<Void>();
        var envelope = new AudioCommandEnvelope(command, completion);
        if (!queue.offer(envelope)) {
            return CompletableFuture.failedFuture(
                    new AudioException("Audio command queue is full (capacity=" + capacity + ")")
            );
        }
        return completion;
    }

    public <T> CompletableFuture<T> submit(AudioTask<T> task) {
        var completion = new CompletableFuture<T>();
        var envelopeCompletion = submit(new AudioCommand.TaskCommand<>(task, completion));
        return envelopeCompletion.thenCompose(ignored -> completion);
    }

    public <T> T execute(AudioTask<T> task) {
        return execute(task, 5, TimeUnit.SECONDS);
    }

    public <T> T execute(AudioTask<T> task, long timeout, TimeUnit unit) {
        var future = submit(task);
        try {
            return future.get(timeout, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AudioException("Interrupted while waiting for audio thread", e);
        } catch (java.util.concurrent.ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof AudioException audioException) {
                throw audioException;
            }
            throw new AudioException("Audio task failed", cause);
        } catch (java.util.concurrent.TimeoutException e) {
            throw new AudioException("Timed out while waiting for audio thread", e);
        }
    }

    public int queuedCommands() {
        return queue.size();
    }

    public long completedCommands() {
        return completedCommands.get();
    }

    public long failedCommands() {
        return failedCommands.get();
    }

    private void runLoop() {
        while (running.get()) {
            AudioCommandEnvelope envelope = null;
            try {
                envelope = queue.poll(100, TimeUnit.MILLISECONDS);
                if (envelope == null) {
                    continue;
                }
                executeEnvelope(envelope);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Throwable t) {
                failedCommands.incrementAndGet();
                if (envelope != null) {
                    envelope.completion().completeExceptionally(t);
                }
                errorHandler.accept(t);
            }
        }
        var remaining = new ArrayList<AudioCommandEnvelope>();
        queue.drainTo(remaining);
        for (var pending : remaining) {
            pending.completion().completeExceptionally(new AudioException("Audio thread closed before command completed"));
        }
    }

    private void executeEnvelope(AudioCommandEnvelope envelope) {
        try {
            AudioCommand command = envelope.command();
            if (command instanceof AudioCommand.TaskCommand<?> taskCommand) {
                Object result = taskCommand.task().run();
                completeTask(taskCommand, result);
            } else {
                commandHandler.accept(command);
            }
            completedCommands.incrementAndGet();
            envelope.completion().complete(null);
        } catch (Throwable t) {
            failedCommands.incrementAndGet();
            if (envelope.command() instanceof AudioCommand.TaskCommand<?> taskCommand) {
                taskCommand.completion().completeExceptionally(t);
            }
            envelope.completion().completeExceptionally(t);
            errorHandler.accept(t);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> void completeTask(AudioCommand.TaskCommand<T> taskCommand, Object result) {
        taskCommand.completion().complete((T) result);
    }

    @Override
    public void close() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        thread.interrupt();
        try {
            thread.join(5_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
