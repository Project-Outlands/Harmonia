package top.outlands.harmonia.core.source;

import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.core.command.AudioCommand;
import top.outlands.harmonia.spi.backend.BackendBuffer;
import top.outlands.harmonia.spi.backend.BackendChannel;

import java.util.Objects;

public final class ManagedAudioSource implements AudioSource {
    private final PlaybackHandle handle;
    private final SourceCommandSink commandSink;
    private volatile PlaybackState state = PlaybackState.CREATED;
    private volatile float volume;
    private volatile float pitch;
    private volatile AudioPosition position;
    private volatile AudioVelocity velocity;
    private volatile AttenuationModel attenuation;
    private volatile RolloffModel rolloff;
    private volatile boolean looping;
    private volatile BackendChannel channel;
    private volatile BackendBuffer buffer;
    private final boolean streaming;
    private volatile float priority;
    private final boolean relativeToListener;

    public ManagedAudioSource(
            PlaybackHandle handle,
            SourceCommandSink commandSink,
            float volume,
            float pitch,
            AudioPosition position,
            AudioVelocity velocity,
            AttenuationModel attenuation,
            RolloffModel rolloff,
            boolean looping,
            boolean streaming,
            float priority,
            boolean relativeToListener
    ) {
        this.handle = Objects.requireNonNull(handle, "handle");
        this.commandSink = Objects.requireNonNull(commandSink, "commandSink");
        this.volume = volume;
        this.pitch = pitch;
        this.position = Objects.requireNonNull(position, "position");
        this.velocity = Objects.requireNonNull(velocity, "velocity");
        this.attenuation = Objects.requireNonNull(attenuation, "attenuation");
        this.rolloff = Objects.requireNonNull(rolloff, "rolloff");
        this.looping = looping;
        this.streaming = streaming;
        this.priority = priority;
        this.relativeToListener = relativeToListener;
    }

    @Override
    public PlaybackHandle handle() {
        return handle;
    }

    @Override
    public PlaybackState state() {
        return state;
    }

    public void state(PlaybackState state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    @Override
    public float volume() {
        return volume;
    }

    @Override
    public float pitch() {
        return pitch;
    }

    @Override
    public AudioPosition position() {
        return position;
    }

    @Override
    public AudioVelocity velocity() {
        return velocity;
    }

    @Override
    public AttenuationModel attenuation() {
        return attenuation;
    }

    @Override
    public RolloffModel rolloff() {
        return rolloff;
    }

    @Override
    public boolean looping() {
        return looping;
    }

    public BackendChannel channel() {
        return channel;
    }

    /** Which channel pool this source belongs to. */
    public boolean streaming() {
        return streaming;
    }

    /**
     * How much this source asked to be kept: {@link top.outlands.harmonia.api.playback.PlaybackRequest#priority()}
     * unless {@link #setPriority(float)} changed it since. Anything above zero means it is never replaced to make
     * room for another source.
     */
    @Override
    public float priority() {
        return priority;
    }

    public boolean relativeToListener() {
        return relativeToListener;
    }

    public void channel(BackendChannel channel) {
        this.channel = channel;
    }

    public BackendBuffer buffer() {
        return buffer;
    }

    public void buffer(BackendBuffer buffer) {
        this.buffer = buffer;
    }

    public void setVolumeInternal(float volume) {
        this.volume = volume;
    }

    public void setPitchInternal(float pitch) {
        this.pitch = pitch;
    }

    public void setPositionInternal(AudioPosition position) {
        this.position = position;
    }

    public void setVelocityInternal(AudioVelocity velocity) {
        this.velocity = velocity;
    }

    public void setAttenuationInternal(AttenuationModel attenuation) {
        this.attenuation = attenuation;
    }

    public void setRolloffInternal(RolloffModel rolloff) {
        this.rolloff = rolloff;
    }

    public void setLoopingInternal(boolean looping) {
        this.looping = looping;
    }

    public void setPriorityInternal(float priority) {
        this.priority = priority;
    }

    @Override
    public void setVolume(float volume) {
        if (!Float.isFinite(volume) || volume < 0.0F) {
            throw new IllegalArgumentException("volume must be finite and non-negative");
        }
        commandSink.accept(new AudioCommand.SetVolumeCommand(handle, volume));
    }

    @Override
    public void setPitch(float pitch) {
        if (!Float.isFinite(pitch) || pitch <= 0.0F) {
            throw new IllegalArgumentException("pitch must be finite and positive");
        }
        commandSink.accept(new AudioCommand.SetPitchCommand(handle, pitch));
    }

    @Override
    public void setPosition(AudioPosition position) {
        commandSink.accept(new AudioCommand.SetPositionCommand(handle, Objects.requireNonNull(position, "position")));
    }

    @Override
    public void setVelocity(AudioVelocity velocity) {
        commandSink.accept(new AudioCommand.SetVelocityCommand(handle, Objects.requireNonNull(velocity, "velocity")));
    }

    @Override
    public void setAttenuation(AttenuationModel attenuation) {
        commandSink.accept(new AudioCommand.SetAttenuationCommand(handle, Objects.requireNonNull(attenuation, "attenuation")));
    }

    @Override
    public void setRolloff(RolloffModel rolloff) {
        commandSink.accept(new AudioCommand.SetRolloffCommand(handle, Objects.requireNonNull(rolloff, "rolloff")));
    }

    @Override
    public void setLooping(boolean looping) {
        commandSink.accept(new AudioCommand.SetLoopingCommand(handle, looping));
    }

    @Override
    public void setPriority(float priority) {
        if (!Float.isFinite(priority)) {
            throw new IllegalArgumentException("priority must be finite");
        }
        commandSink.accept(new AudioCommand.SetPriorityCommand(handle, priority));
    }

    @Override
    public void seek(long frameIndex) {
        commandSink.accept(new AudioCommand.SeekCommand(handle, frameIndex));
    }

    @Override
    public void play() {
        commandSink.accept(new AudioCommand.ResumeCommand(handle));
    }

    @Override
    public void pause() {
        commandSink.accept(new AudioCommand.PauseCommand(handle));
    }

    @Override
    public void stop() {
        commandSink.accept(new AudioCommand.StopCommand(handle, top.outlands.harmonia.api.lifecycle.StopReason.USER_REQUESTED));
    }
}
