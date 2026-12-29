package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL10;
import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.spi.backend.BackendChannel;

public final class OpenALChannel implements BackendChannel, OpenALListener.Channel {
    private final int pointer;
    private final AudioChannelId id;
    private final int bufferPointer;
    private final OpenALListener listener;
    private volatile boolean closed;
    private volatile float volume = 1.0F;
    private volatile float pitch = 1.0F;
    private volatile AudioPosition position = AudioPosition.ZERO;
    private volatile AudioVelocity velocity = AudioVelocity.ZERO;
    private volatile AttenuationModel attenuation = AttenuationModel.NONE;
    private volatile RolloffModel rolloff = RolloffModel.DEFAULT;
    private volatile boolean looping;
    private volatile boolean relative;

    OpenALChannel(int pointer, AudioChannelId id, int bufferPointer, OpenALListener listener) {
        this.pointer = pointer;
        this.id = id;
        this.bufferPointer = bufferPointer;
        this.listener = listener;
        listener.register(this);
    }

    int pointer() {
        return pointer;
    }

    @Override
    public AudioChannelId id() {
        return id;
    }

    @Override
    public void play() {
        AL10.alSourcePlay(pointer);
        OpenALErrorChecker.checkAl("alSourcePlay");
    }

    @Override
    public void pause() {
        AL10.alSourcePause(pointer);
        OpenALErrorChecker.checkAl("alSourcePause");
    }

    @Override
    public void stop() {
        AL10.alSourceStop(pointer);
        OpenALErrorChecker.checkAl("alSourceStop");
    }

    @Override
    public void rewind() {
        AL10.alSourceRewind(pointer);
        OpenALErrorChecker.checkAl("alSourceRewind");
    }

    @Override
    public boolean playing() {
        return AL10.alGetSourcei(pointer, AL10.AL_SOURCE_STATE) == AL10.AL_PLAYING;
    }

    @Override
    public void setVolume(float volume) {
        this.volume = volume;
        applyGain();
    }

    @Override
    public void setPitch(float pitch) {
        AL10.alSourcef(pointer, AL10.AL_PITCH, pitch);
        OpenALErrorChecker.checkAl("alSourcef(AL_PITCH)");
        this.pitch = pitch;
    }

    @Override
    public void setPosition(AudioPosition position) {
        AL10.alSource3f(pointer, AL10.AL_POSITION, position.x(), position.y(), position.z());
        OpenALErrorChecker.checkAl("alSource3f(AL_POSITION)");
        this.position = position;
        applyGain();
    }

    @Override
    public void setVelocity(AudioVelocity velocity) {
        AL10.alSource3f(pointer, AL10.AL_VELOCITY, velocity.x(), velocity.y(), velocity.z());
        OpenALErrorChecker.checkAl("alSource3f(AL_VELOCITY)");
        this.velocity = velocity;
    }

    @Override
    public void setAttenuation(AttenuationModel attenuation) {
        this.attenuation = attenuation;
        applyGain();
    }

    @Override
    public void setRolloff(RolloffModel rolloff) {
        this.rolloff = rolloff;
        applyGain();
    }

    @Override
    public void setLooping(boolean looping) {
        AL10.alSourcei(pointer, AL10.AL_LOOPING, looping ? AL10.AL_TRUE : AL10.AL_FALSE);
        OpenALErrorChecker.checkAl("alSourcei(AL_LOOPING)");
        this.looping = looping;
    }

    @Override
    public void setRelative(boolean relative) {
        AL10.alSourcei(pointer, AL10.AL_SOURCE_RELATIVE, relative ? AL10.AL_TRUE : AL10.AL_FALSE);
        OpenALErrorChecker.checkAl("alSourcei(AL_SOURCE_RELATIVE)");
        this.relative = relative;
        applyGain();
    }

    @Override
    public void listenerMoved() {
        applyGain();
    }

    private void applyGain() {
        OpenALDistance.applyGain(pointer, volume, listener.position(), position, attenuation, rolloff, relative);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        listener.unregister(this);
        try {
            AL10.alSourceStop(pointer);
            AL10.alDeleteSources(pointer);
            OpenALErrorChecker.checkAl("alDeleteSources");
        } finally {
            // Nothing else to release for a static source.
        }
    }
}
