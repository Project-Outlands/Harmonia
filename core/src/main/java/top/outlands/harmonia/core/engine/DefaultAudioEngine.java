package top.outlands.harmonia.core.engine;

import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.AudioEngineInfo;
import top.outlands.harmonia.api.AudioEngineState;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.*;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.codec.DecoderRegistry;
import top.outlands.harmonia.core.buffer.BufferCache;
import top.outlands.harmonia.core.channel.ChannelRegistry;
import top.outlands.harmonia.core.command.AudioCommand;
import top.outlands.harmonia.core.lifecycle.AudioEventPublisher;
import top.outlands.harmonia.core.lifecycle.ContextGenerationManager;
import top.outlands.harmonia.core.resource.AudioResourceRepository;
import top.outlands.harmonia.core.scheduler.AudioThreadExecutor;
import top.outlands.harmonia.core.source.ManagedAudioSource;
import top.outlands.harmonia.core.source.SourceRegistry;
import top.outlands.harmonia.core.stats.EngineStatistics;
import top.outlands.harmonia.core.stream.PcmRingBuffer;
import top.outlands.harmonia.core.stream.RawPcmStream;
import top.outlands.harmonia.core.stream.StreamSession;
import top.outlands.harmonia.core.stream.StreamSessionManager;
import top.outlands.harmonia.spi.backend.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class DefaultAudioEngine implements AudioEngine {
    private static final System.Logger LOGGER = System.getLogger(DefaultAudioEngine.class.getName());

    private final EngineConfig config;
    private final AtomicReference<AudioEngineState> state = new AtomicReference<>(AudioEngineState.NEW);
    private final ContextGenerationManager generationManager = new ContextGenerationManager();
    private final AudioEventPublisher eventPublisher = new AudioEventPublisher();
    private final SourceRegistry sourceRegistry = new SourceRegistry();
    private final ChannelRegistry channelRegistry = new ChannelRegistry();
    private final EngineStatistics statistics = new EngineStatistics();
    private final AtomicLong sourceIds = new AtomicLong();
    private final AtomicLong channelIds = new AtomicLong();
    private final AtomicLong bufferIds = new AtomicLong();
    private final AtomicLong commandSequences = new AtomicLong();
    private final AudioThreadExecutor executor;
    private final AudioResourceRepository resourceRepository;
    private final BufferCache bufferCache;
    private final StreamSessionManager streamSessionManager;

    private volatile BackendDevice device;
    private volatile BackendContext context;
    private volatile float masterVolume = 1.0F;
    private volatile float listenerX;
    private volatile float listenerY;
    private volatile float listenerZ;
    private volatile float lookX;
    private volatile float lookY;
    private volatile float lookZ = -1.0F;
    private volatile float upX;
    private volatile float upY = 1.0F;
    private volatile float upZ;
    private volatile float listenerVelocityX;
    private volatile float listenerVelocityY;
    private volatile float listenerVelocityZ;

    public DefaultAudioEngine(EngineConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        this.resourceRepository = new AudioResourceRepository(
                config.resourceResolver(),
                new DecoderRegistry()
        );
        this.bufferCache = new BufferCache(config.maxCachedBuffers(), config.maxCachedBytes());
        this.streamSessionManager = new StreamSessionManager(
                eventPublisher::publish,
                (handle, reason) -> handleStreamEnded(handle, reason, true)
        );
        this.executor = new AudioThreadExecutor(
                config.commandQueueCapacity(),
                this::handleCommand,
                this::handleAudioThreadError
        );
    }

    @Override
    public void initialize() {
        requireState(AudioEngineState.NEW, "initialize");
        transitionTo(AudioEngineState.INITIALIZING);
        try {
            await(submitCommand(new AudioCommand.InitializeCommand()));
            transitionTo(AudioEngineState.RUNNING);
        } catch (RuntimeException e) {
            transitionTo(AudioEngineState.FAILED);
            throw e;
        }
    }

    @Override
    public AudioEngineInfo info() {
        return new AudioEngineInfo(config.name(), config.version(), config.backend().name());
    }

    @Override
    public AudioEngineState state() {
        return state.get();
    }

    @Override
    public ContextGeneration contextGeneration() {
        return generationManager.current();
    }

    @Override
    public PlaybackHandle play(PlaybackRequest request) {
        requireState(AudioEngineState.RUNNING, "play");
        Objects.requireNonNull(request, "request");

        var handle = new PlaybackHandle(
                new AudioSourceId(sourceIds.incrementAndGet()),
                new AudioChannelId(channelIds.incrementAndGet()),
                generationManager.current(),
                commandSequences.incrementAndGet()
        );
        var source = new ManagedAudioSource(
                handle,
                this::submitCommand,
                request.volume(),
                request.pitch(),
                request.position(),
                request.velocity(),
                request.attenuation(),
                request.rolloff(),
                request.looping(),
                request.streaming(),
                request.priority(),
                request.relativeToListener()
        );
        sourceRegistry.register(source);
        try {
            await(submitCommand(new AudioCommand.PlayCommand(handle, request)));
            return handle;
        } catch (RuntimeException e) {
            sourceRegistry.remove(handle.sourceId());
            source.state(PlaybackState.FAILED);
            throw e;
        }
    }

    @Override
    public AudioSource source(PlaybackHandle handle) {
        return requireSource(handle);
    }

    @Override
    public void stop(PlaybackHandle handle) {
        requireSource(handle);
        await(submitCommand(new AudioCommand.StopCommand(handle, StopReason.USER_REQUESTED)));
    }

    @Override
    public void pause(PlaybackHandle handle) {
        requireSource(handle);
        await(submitCommand(new AudioCommand.PauseCommand(handle)));
    }

    @Override
    public void resume(PlaybackHandle handle) {
        requireSource(handle);
        await(submitCommand(new AudioCommand.ResumeCommand(handle)));
    }

    @Override
    public PlaybackHandle openRawStream(PcmFormat format, StreamingPolicy streamingPolicy) {
        return openRawStream(format, streamingPolicy, 0.0F);
    }

    @Override
    public PlaybackHandle openRawStream(PcmFormat format, StreamingPolicy streamingPolicy, float priority) {
        requireState(AudioEngineState.RUNNING, "openRawStream");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(streamingPolicy, "streamingPolicy");
        if (!Float.isFinite(priority)) {
            throw new IllegalArgumentException("priority must be finite");
        }
        int frameSize = format.bytesPerFrame();
        int capacity = config.streamBufferSize() * config.streamBufferCount() * 4;
        capacity -= capacity % frameSize;
        var stream = new RawPcmStream(format, capacity, streamingPolicy);
        return play(new PlaybackRequest(
                null,
                stream,
                true,
                false,
                1.0F,
                1.0F,
                AudioPosition.ZERO,
                AudioVelocity.ZERO,
                AttenuationModel.NONE,
                RolloffModel.DEFAULT,
                priority,
                "master",
                false,
                streamingPolicy
        ));
    }

    @Override
    public void feedRawAudioData(PlaybackHandle handle, byte[] pcmData) {
        var session = streamSessionManager.get(handle);
        if (session == null) {
            throw new AudioException("Raw stream is not active: " + handle);
        }
        Objects.requireNonNull(pcmData, "pcmData");
        session.feed(pcmData, 0, pcmData.length);
    }

    @Override
    public void finishRawInput(PlaybackHandle handle) {
        requireSource(handle);
        var session = streamSessionManager.get(handle);
        if (session == null) {
            throw new AudioException("Raw stream is not active: " + handle);
        }
        session.finishInput();
    }

    @Override
    public void update(long gameTimeNanos) {
        if (state.get() != AudioEngineState.CLOSED) {
            submitCommand(new AudioCommand.UpdateCommand(gameTimeNanos));
        }
    }

    @Override
    public void reload(ReloadReason reason) {
        requireState(AudioEngineState.RUNNING, "reload");
        Objects.requireNonNull(reason, "reason");
        transitionTo(AudioEngineState.RELOADING);
        try {
            await(submitCommand(new AudioCommand.ReloadCommand(reason)));
            transitionTo(AudioEngineState.RUNNING);
        } catch (RuntimeException e) {
            transitionTo(AudioEngineState.FAILED);
            throw e;
        }
    }

    @Override
    public void suspend() {
        requireState(AudioEngineState.RUNNING, "suspend");
        transitionTo(AudioEngineState.SUSPENDED);
        try {
            await(submitCommand(new AudioCommand.SuspendCommand()));
        } catch (RuntimeException e) {
            transitionTo(AudioEngineState.FAILED);
            throw e;
        }
    }

    @Override
    public void resumeEngine() {
        requireState(AudioEngineState.SUSPENDED, "resumeEngine");
        transitionTo(AudioEngineState.RUNNING);
        try {
            await(submitCommand(new AudioCommand.ResumeEngineCommand()));
        } catch (RuntimeException e) {
            transitionTo(AudioEngineState.FAILED);
            throw e;
        }
    }

    @Override
    public void setMasterVolume(float volume) {
        if (!Float.isFinite(volume) || volume < 0.0F) {
            throw new IllegalArgumentException("Master volume must be finite and non-negative");
        }
        masterVolume = volume;
        if (state.get() == AudioEngineState.RUNNING
                || state.get() == AudioEngineState.RELOADING
                || state.get() == AudioEngineState.SUSPENDED) {
            submitCommand(new AudioCommand.SetMasterVolumeCommand(volume));
        }
    }

    @Override
    public float getMasterVolume() {
        return masterVolume;
    }

    @Override
    public void setListenerPosition(float x, float y, float z) {
        listenerX = x;
        listenerY = y;
        listenerZ = z;
        if (state.get() == AudioEngineState.RUNNING
                || state.get() == AudioEngineState.RELOADING
                || state.get() == AudioEngineState.SUSPENDED) {
            submitCommand(new AudioCommand.SetListenerPositionCommand(x, y, z));
        }
    }

    @Override
    public void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ) {
        lookX = x;
        lookY = y;
        lookZ = z;
        this.upX = upX;
        this.upY = upY;
        this.upZ = upZ;
        if (state.get() == AudioEngineState.RUNNING
                || state.get() == AudioEngineState.RELOADING
                || state.get() == AudioEngineState.SUSPENDED) {
            submitCommand(new AudioCommand.SetListenerOrientationCommand(x, y, z, upX, upY, upZ));
        }
    }

    @Override
    public void setListenerVelocity(float x, float y, float z) {
        listenerVelocityX = x;
        listenerVelocityY = y;
        listenerVelocityZ = z;
        if (state.get() == AudioEngineState.RUNNING
                || state.get() == AudioEngineState.RELOADING
                || state.get() == AudioEngineState.SUSPENDED) {
            submitCommand(new AudioCommand.SetListenerVelocityCommand(x, y, z));
        }
    }

    @Override
    public <T> CompletableFuture<T> submit(AudioTask<T> task) {
        Objects.requireNonNull(task, "task");
        if (state.get() == AudioEngineState.CLOSED) {
            return CompletableFuture.failedFuture(new AudioException("Audio engine is closed"));
        }
        return executor.submit(task);
    }

    @Override
    public <T> T executeOnAudioThread(AudioTask<T> task) {
        return executor.execute(task);
    }

    @Override
    public void addListener(AudioEngineListener listener) {
        eventPublisher.addListener(listener);
    }

    @Override
    public void removeListener(AudioEngineListener listener) {
        eventPublisher.removeListener(listener);
    }

    @Override
    public AudioEngineSnapshot snapshot() {
        return new AudioEngineSnapshot(
                state.get(),
                generationManager.current(),
                sourceRegistry.size(),
                executor.queuedCommands(),
                statistics.completedCommands(),
                statistics.failedCommands(),
                statistics.droppedCommands()
        );
    }

    @Override
    public void close() {
        if (state.get() == AudioEngineState.CLOSED) {
            return;
        }
        try {
            executor.submit(new AudioCommand.CloseCommand()).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            handleAudioThreadError(e);
        } finally {
            executor.close();
            transitionTo(AudioEngineState.CLOSED);
        }
    }

    CompletableFuture<Void> submitCommand(AudioCommand command) {
        if (state.get() == AudioEngineState.CLOSED) {
            return CompletableFuture.failedFuture(new AudioException("Audio engine is closed"));
        }
        var future = executor.submit(command);
        if (future.isCompletedExceptionally()) {
            long dropped = statistics.commandDropped();
            if (dropped == 1L || dropped % 1_000L == 0L) {
                LOGGER.log(
                        System.Logger.Level.WARNING,
                        "Dropped audio command {0}: the command queue is full or the audio thread is closed",
                        command.getClass().getSimpleName()
                );
            }
        }
        return future;
    }

    private void handleCommand(AudioCommand command) {
        switch (command) {
            case AudioCommand.InitializeCommand ignored -> openBackend();
            case AudioCommand.PlayCommand play -> handlePlay(play);
            case AudioCommand.StopCommand stop -> handleStop(stop);
            case AudioCommand.PauseCommand pause -> handlePause(pause);
            case AudioCommand.ResumeCommand resume -> handleResume(resume);
            case AudioCommand.SetVolumeCommand set -> handleSetVolume(set);
            case AudioCommand.SetPitchCommand set -> handleSetPitch(set);
            case AudioCommand.SetPositionCommand set -> handleSetPosition(set);
            case AudioCommand.SetVelocityCommand set -> handleSetVelocity(set);
            case AudioCommand.SetAttenuationCommand set -> handleSetAttenuation(set);
            case AudioCommand.SetRolloffCommand set -> handleSetRolloff(set);
            case AudioCommand.SetLoopingCommand set -> handleSetLooping(set);
            case AudioCommand.SetPriorityCommand set -> handleSetPriority(set);
            case AudioCommand.SeekCommand seek -> handleSeek(seek);
            case AudioCommand.FeedRawAudioDataCommand feed -> handleFeedRawAudioData(feed);
            case AudioCommand.FinishRawInputCommand finish -> handleFinishRawInput(finish);
            case AudioCommand.SetMasterVolumeCommand set -> handleSetMasterVolume(set);
            case AudioCommand.SetListenerPositionCommand set -> handleSetListenerPosition(set);
            case AudioCommand.SetListenerOrientationCommand set -> handleSetListenerOrientation(set);
            case AudioCommand.SetListenerVelocityCommand set -> handleSetListenerVelocity(set);
            case AudioCommand.UpdateCommand ignored -> {
                streamSessionManager.updateAll();
                updateStaticSources();
            }
            case AudioCommand.ReloadCommand ignored -> recreateBackend();
            case AudioCommand.SuspendCommand ignored -> stopAllSources(StopReason.SUSPEND);
            case AudioCommand.ResumeEngineCommand ignored -> {
                // Sources stopped by suspend are intentionally not restarted in Phase 1.
            }
            case AudioCommand.CloseCommand ignored -> shutdownBackend();
            case AudioCommand.TaskCommand<?> ignored -> {
                throw new IllegalStateException("Task commands must be executed by AudioThreadExecutor");
            }
        }
        statistics.commandCompleted();
    }

    private void handlePlay(AudioCommand.PlayCommand command) {
        var handle = command.handle();
        var source = requireSource(handle);
        if (!admit(command.request())) {
            refuse(handle, source, command.request());
            return;
        }
        BackendBuffer buffer = null;
        BackendChannel channel = null;
        StreamSession session = null;
        try {
            PlaybackRequest request = command.request();
            if (request.streaming()) {
                if (request.resourceKey() != null) {
                    try {
                        request = request.withStream(resourceRepository.openStream(request.resourceKey()));
                    } catch (IOException e) {
                        throw new AudioException("Failed to open streaming resource " + request.resourceKey(), e);
                    }
                }
                var format = request.stream().format();
                channel = config.backend().createStreamingChannel(requireContext(), format, request);
                applyChannelSettings(channel, source);
                channelRegistry.register(handle.channelId(), channel);
                source.channel(channel);

                PcmRingBuffer ringBuffer;
                if (request.stream() instanceof RawPcmStream raw) {
                    ringBuffer = raw.ringBuffer();
                } else {
                    int frameSize = format.bytesPerFrame();
                    int capacity = config.streamBufferSize() * config.streamBufferCount() * 4;
                    capacity -= capacity % frameSize;
                    ringBuffer = new PcmRingBuffer(format, capacity);
                }
                session = new StreamSession(
                        handle,
                        request,
                        ringBuffer,
                        (BackendStreamingChannel) channel,
                        eventPublisher::publish
                );
                streamSessionManager.register(session);
                session.start();
                source.state(PlaybackState.PLAYING);
                eventPublisher.publish(new AudioEngineEvent.PlaybackStartedEvent(handle));
                return;
            }

            AudioBuffer audioBuffer;
            if (request.resourceKey() != null) {
                var key = request.resourceKey();
                audioBuffer = bufferCache.getOrCreate(key, () -> {
                    try {
                        return resourceRepository.load(key);
                    } catch (IOException e) {
                        throw new AudioException("Failed to decode audio resource " + key, e);
                    }
                });
            } else {
                audioBuffer = readAllPcm(request);
            }
            buffer = config.backend().createBuffer(requireContext(), audioBuffer);
            source.buffer(buffer);
            channel = config.backend().createChannel(requireContext(), buffer, request);
            applyChannelSettings(channel, source);
            channelRegistry.register(handle.channelId(), channel);
            source.channel(channel);
            channel.play();
            source.state(PlaybackState.PLAYING);
            eventPublisher.publish(new AudioEngineEvent.PlaybackStartedEvent(handle));
        } catch (Exception e) {
            if (session != null) {
                streamSessionManager.remove(handle);
            }
            closeQuietly(channel);
            closeQuietly(buffer);
            channelRegistry.remove(handle.channelId());
            source.channel(null);
            source.buffer(null);
            source.state(PlaybackState.FAILED);
            eventPublisher.publish(new AudioEngineEvent.PlaybackStoppedEvent(handle, StopReason.FAILURE));
            throw e instanceof RuntimeException runtime ? runtime : new AudioException("Playback failed", e);
        }
    }

    /**
     * Decides whether a new source gets a voice, and makes room for it when a pool is full.
     *
     * <p>Static and streaming sources sit in separate pools, as in Paulscode and in current vanilla, and the two
     * pools together never hold more sources than their limits add up to. Streaming sources take precedence: a
     * stream may borrow a static slot that nothing is using, a static source never takes a streaming slot, and an
     * audible stream is never replaced - background music, a record and a mod's music keep playing, and a new
     * stream is refused instead (which is also what current vanilla does when its pool is full). A static source
     * gets a slot of its own pool that no stream has borrowed; failing that the quietest static source goes first,
     * then the oldest, and a stream that cannot be heard gives a borrowed slot back. A source that asked for
     * priority is never replaced.
     *
     * @return false when the source must not be started
     */
    private boolean admit(PlaybackRequest request) {
        var statics = activeSources(false);
        var streams = activeSources(true);
        if (request.streaming()) {
            if (streams.size() < config.maxStreamingChannels()) {
                return true;
            }
            if (statics.size() + streams.size() < config.maxStaticChannels() + config.maxStreamingChannels()) {
                return true;
            }
            var victim = leastImportant(streams, true);
            if (victim == null) {
                return false;
            }
            evict(victim);
            return true;
        }
        int borrowed = Math.max(0, streams.size() - config.maxStreamingChannels());
        if (statics.size() + borrowed < config.maxStaticChannels()) {
            return true;
        }
        var victim = leastImportant(statics, false);
        if (victim == null && borrowed > 0) {
            // No static source can go, but the static pool is not full of static sources: streams are holding
            // slots in it. One that cannot be heard hands its slot back, the way it makes room for another stream.
            victim = leastImportant(streams, true);
        }
        if (victim == null) {
            return false;
        }
        evict(victim);
        return true;
    }

    private List<ManagedAudioSource> activeSources(boolean streaming) {
        return sourceRegistry.values().stream()
                .filter(candidate -> candidate.streaming() == streaming && candidate.channel() != null)
                .toList();
    }

    private ManagedAudioSource leastImportant(List<ManagedAudioSource> pool, boolean streaming) {
        ManagedAudioSource victim = null;
        float victimAudibility = Float.MAX_VALUE;
        for (var candidate : pool) {
            if (candidate.priority() > 0.0F) {
                continue;
            }
            float audibility = audibility(candidate);
            if (streaming && audibility > 0.0F) {
                continue;
            }
            if (victim == null
                    || audibility < victimAudibility
                    || (audibility == victimAudibility
                        && candidate.handle().sourceId().value() < victim.handle().sourceId().value())) {
                victim = candidate;
                victimAudibility = audibility;
            }
        }
        return victim;
    }

    /** How loud a source is at the listener right now, 0 meaning it cannot be heard at all. */
    private float audibility(ManagedAudioSource source) {
        float distance = source.relativeToListener()
                ? 0.0F
                : DistanceAttenuation.distance(new AudioPosition(listenerX, listenerY, listenerZ), source.position());
        return source.volume() * masterVolume
                * DistanceAttenuation.gain(source.attenuation(), source.rolloff(), distance);
    }

    private void evict(ManagedAudioSource victim) {
        statistics.channelLimitEvicted();
        handleStop(new AudioCommand.StopCommand(victim.handle(), StopReason.CHANNEL_LIMIT));
    }

    private void refuse(PlaybackHandle handle, ManagedAudioSource source, PlaybackRequest request) {
        statistics.channelLimitRefused();
        // The caller handed the stream over when it asked for playback, so nobody else can close it.
        closeQuietly(request.stream());
        sourceRegistry.remove(handle.sourceId());
        source.channel(null);
        source.state(PlaybackState.STOPPED);
        channelRegistry.remove(handle.channelId());
        eventPublisher.publish(new AudioEngineEvent.PlaybackStoppedEvent(handle, StopReason.CHANNEL_LIMIT));
        LOGGER.log(
                System.Logger.Level.DEBUG,
                "Refused {0}: the {1} channel pool is full",
                handle,
                request.streaming() ? "streaming" : "static"
        );
    }

    private void handleStop(AudioCommand.StopCommand command) {
        var source = sourceRegistry.get(command.handle().sourceId());
        if (source == null) {
            return;
        }
        var session = streamSessionManager.remove(command.handle());
        var channel = source.channel();
        if (channel != null && session == null) {
            try {
                channel.stop();
            } finally {
                closeQuietly(channel);
            }
        }
        source.channel(null);
        closeQuietly(source.buffer());
        source.buffer(null);
        source.state(PlaybackState.STOPPED);
        channelRegistry.remove(command.handle().channelId());
        sourceRegistry.remove(command.handle().sourceId());
        eventPublisher.publish(new AudioEngineEvent.PlaybackStoppedEvent(command.handle(), command.reason()));
    }

    private void handlePause(AudioCommand.PauseCommand command) {
        var source = requireSource(command.handle());
        // A streaming session has to know about the pause, otherwise its next pump would start the channel again.
        var session = streamSessionManager.get(command.handle());
        if (session != null) {
            session.pause();
            source.state(PlaybackState.PAUSED);
            return;
        }
        var channel = source.channel();
        if (channel != null) {
            channel.pause();
            source.state(PlaybackState.PAUSED);
        }
    }

    private void handleResume(AudioCommand.ResumeCommand command) {
        var source = requireSource(command.handle());
        var session = streamSessionManager.get(command.handle());
        if (session != null) {
            session.resume();
            source.state(PlaybackState.PLAYING);
            return;
        }
        var channel = source.channel();
        if (channel != null) {
            channel.play();
            source.state(PlaybackState.PLAYING);
        }
    }

    private void handleSeek(AudioCommand.SeekCommand command) {
        var session = streamSessionManager.get(command.handle());
        if (session == null) {
            throw new AudioException("Stream is not active: " + command.handle());
        }
        session.seek(command.frameIndex());
    }

    private void handleFeedRawAudioData(AudioCommand.FeedRawAudioDataCommand command) {
        var session = streamSessionManager.get(command.handle());
        if (session == null) {
            throw new AudioException("Raw stream is not active: " + command.handle());
        }
        session.feed(command.pcmData(), 0, command.pcmData().length);
    }

    private void handleFinishRawInput(AudioCommand.FinishRawInputCommand command) {
        var session = streamSessionManager.get(command.handle());
        if (session == null) {
            throw new AudioException("Raw stream is not active: " + command.handle());
        }
        session.finishInput();
    }

    private void handleSetMasterVolume(AudioCommand.SetMasterVolumeCommand command) {
        for (var source : sourceRegistry.values()) {
            var channel = source.channel();
            if (channel != null) {
                channel.setVolume(source.volume() * command.volume());
            }
        }
    }

    private void handleSetListenerPosition(AudioCommand.SetListenerPositionCommand command) {
        requireContext().setListenerPosition(command.x(), command.y(), command.z());
    }

    private void handleSetListenerOrientation(AudioCommand.SetListenerOrientationCommand command) {
        requireContext().setListenerOrientation(
                command.x(), command.y(), command.z(),
                command.upX(), command.upY(), command.upZ()
        );
    }

    private void handleSetListenerVelocity(AudioCommand.SetListenerVelocityCommand command) {
        requireContext().setListenerVelocity(command.x(), command.y(), command.z());
    }

    private void handleStreamEnded(PlaybackHandle handle, StopReason reason) {
        handleStreamEnded(handle, reason, false);
    }

    /**
     * @param channelAlreadyClosed a streaming session owns its channel and closed it when it was removed, so it
     *                             must not be closed a second time here
     */
    private void handleStreamEnded(PlaybackHandle handle, StopReason reason, boolean channelAlreadyClosed) {
        var source = sourceRegistry.remove(handle.sourceId());
        if (source == null) {
            return;
        }
        if (!channelAlreadyClosed) {
            closeQuietly(source.channel());
        }
        source.channel(null);
        closeQuietly(source.buffer());
        source.buffer(null);
        source.state(PlaybackState.STOPPED);
        channelRegistry.remove(handle.channelId());
        eventPublisher.publish(new AudioEngineEvent.PlaybackStoppedEvent(handle, reason));
    }

    private void updateStaticSources() {
        for (var source : sourceRegistry.values()) {
            if (source.state() != PlaybackState.PLAYING || streamSessionManager.get(source.handle()) != null) {
                continue;
            }
            var channel = source.channel();
            if (channel != null && !channel.playing()) {
                handleStreamEnded(source.handle(), StopReason.PLAYBACK_ENDED);
            }
        }
    }

    private void handleSetVolume(AudioCommand.SetVolumeCommand command) {
        var source = requireSource(command.handle());
        source.setVolumeInternal(command.volume());
        if (source.channel() != null) {
            source.channel().setVolume(command.volume() * masterVolume);
        }
    }

    private void handleSetPitch(AudioCommand.SetPitchCommand command) {
        var source = requireSource(command.handle());
        source.setPitchInternal(command.pitch());
        if (source.channel() != null) {
            source.channel().setPitch(command.pitch());
        }
    }

    private void handleSetPosition(AudioCommand.SetPositionCommand command) {
        var source = requireSource(command.handle());
        source.setPositionInternal(command.position());
        if (source.channel() != null) {
            source.channel().setPosition(command.position());
        }
    }

    private void handleSetVelocity(AudioCommand.SetVelocityCommand command) {
        var source = requireSource(command.handle());
        source.setVelocityInternal(command.velocity());
        if (source.channel() != null) {
            source.channel().setVelocity(command.velocity());
        }
    }

    private void handleSetAttenuation(AudioCommand.SetAttenuationCommand command) {
        var source = requireSource(command.handle());
        source.setAttenuationInternal(command.attenuation());
        if (source.channel() != null) {
            source.channel().setAttenuation(command.attenuation());
        }
    }

    private void handleSetRolloff(AudioCommand.SetRolloffCommand command) {
        var source = requireSource(command.handle());
        source.setRolloffInternal(command.rolloff());
        if (source.channel() != null) {
            source.channel().setRolloff(command.rolloff());
        }
    }

    private void handleSetLooping(AudioCommand.SetLoopingCommand command) {
        var source = requireSource(command.handle());
        source.setLoopingInternal(command.looping());
        var session = streamSessionManager.get(command.handle());
        if (session != null) {
            // A streaming channel loops by being fed again, so the session has to know before its feeder reaches
            // the end of the file.
            session.setLooping(command.looping());
        }
        var channel = source.channel();
        if (channel != null) {
            applyLooping(channel, command.looping());
        }
    }

    private void handleSetPriority(AudioCommand.SetPriorityCommand command) {
        // Nothing on the backend changes: the priority only decides whether this source may be replaced later.
        requireSource(command.handle()).setPriorityInternal(command.priority());
    }

    private void openBackend() {
        try {
            device = config.backend().openDevice();
            context = config.backend().createContext(device, generationManager.current());
            context.makeCurrent(Thread.currentThread());
            applyListenerToContext();
        } catch (Exception e) {
            shutdownBackend();
            throw e instanceof RuntimeException runtime ? runtime : new AudioException("Failed to initialize audio backend", e);
        }
    }

    private void recreateBackend() {
        stopAllSources(StopReason.CONTEXT_RECREATED);
        shutdownBackend();
        var generation = generationManager.next();
        try {
            device = config.backend().openDevice();
            context = config.backend().createContext(device, generation);
            context.makeCurrent(Thread.currentThread());
            applyListenerToContext();
            eventPublisher.publish(new AudioEngineEvent.ContextRecreatedEvent(generation));
        } catch (Exception e) {
            throw e instanceof RuntimeException runtime ? runtime : new AudioException("Failed to recreate audio context", e);
        }
    }

    private void shutdownBackend() {
        stopAllSources(StopReason.ENGINE_CLOSED);
        streamSessionManager.closeAll();
        bufferCache.clear();
        var currentContext = context;
        context = null;
        if (currentContext != null) {
            closeQuietly(currentContext);
        }
        var currentDevice = device;
        device = null;
        if (currentDevice != null) {
            closeQuietly(currentDevice);
        }
        channelRegistry.clear();
    }

    private void stopAllSources(StopReason reason) {
        for (var source : sourceRegistry.values()) {
            handleStop(new AudioCommand.StopCommand(source.handle(), reason));
        }
    }

    private AudioBuffer readAllPcm(PlaybackRequest request) throws IOException {
        var stream = request.stream();
        if (stream == null) {
            throw new AudioException("Playback request has no PCM stream");
        }
        try (stream) {
            var output = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = stream.read(chunk, 0, chunk.length)) != -1) {
                if (read == 0) {
                    continue;
                }
                output.write(chunk, 0, read);
            }
            return new AudioBuffer(
                    new AudioBufferId(bufferIds.incrementAndGet()),
                    stream.format(),
                    output.toByteArray()
            );
        }
    }

    private void applyChannelSettings(BackendChannel channel, ManagedAudioSource source) {
        channel.setVolume(source.volume() * masterVolume);
        channel.setPitch(source.pitch());
        channel.setPosition(source.position());
        channel.setVelocity(source.velocity());
        channel.setAttenuation(source.attenuation());
        channel.setRolloff(source.rolloff());
        applyLooping(channel, source.looping());
        channel.setRelative(false);
    }

    /**
     * A streaming channel loops by re-feeding PCM, never by looping its buffer queue: a queued source that loops
     * reports no processed buffers, so nothing could ever be recycled. Only static channels get the backend flag.
     */
    private static void applyLooping(BackendChannel channel, boolean looping) {
        if (!(channel instanceof BackendStreamingChannel)) {
            channel.setLooping(looping);
        }
    }

    private void applyListenerToContext() {
        var current = requireContext();
        current.setListenerPosition(listenerX, listenerY, listenerZ);
        current.setListenerOrientation(lookX, lookY, lookZ, upX, upY, upZ);
        current.setListenerVelocity(listenerVelocityX, listenerVelocityY, listenerVelocityZ);
    }

    private ManagedAudioSource requireSource(PlaybackHandle handle) {
        Objects.requireNonNull(handle, "handle");
        if (!handle.generation().equals(generationManager.current())) {
            throw new AudioException("Stale playback handle generation: " + handle.generation());
        }
        var source = sourceRegistry.get(handle.sourceId());
        if (source == null) {
            throw new AudioException("Unknown audio source: " + handle.sourceId());
        }
        return source;
    }

    private BackendContext requireContext() {
        var current = context;
        if (current == null) {
            throw new AudioException("Audio backend context is not initialized");
        }
        return current;
    }

    private void requireState(AudioEngineState expected, String operation) {
        var current = state.get();
        if (current != expected) {
            throw new AudioException("Cannot " + operation + " while engine is " + current + ", expected " + expected);
        }
    }

    private void transitionTo(AudioEngineState next) {
        var previous = state.getAndSet(next);
        if (previous != next) {
            eventPublisher.publish(new AudioEngineEvent.EngineStateChangedEvent(previous, next));
        }
    }

    private void handleAudioThreadError(Throwable error) {
        statistics.commandFailed();
        if (state.get() != AudioEngineState.CLOSED) {
            transitionTo(AudioEngineState.FAILED);
        }
    }

    private static void await(CompletableFuture<Void> future) {
        try {
            future.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AudioException("Interrupted while waiting for audio command", e);
        } catch (ExecutionException e) {
            var cause = e.getCause();
            throw cause instanceof AudioException audioException
                    ? audioException
                    : new AudioException("Audio command failed", cause);
        } catch (TimeoutException e) {
            throw new AudioException("Timed out while waiting for audio command", e);
        }
    }

    private static void closeQuietly(AutoCloseable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception ignored) {
                // Best-effort cleanup during error and shutdown paths.
            }
        }
    }
}
