package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.spi.backend.BackendChannel;

public final class OpenALChannel implements BackendChannel {
    private final int pointer;
    private final AudioChannelId id;
    private final int bufferPointer;
    private volatile boolean closed;
    private volatile float volume = 1.0F;
    private volatile float pitch = 1.0F;
    private volatile AudioPosition position = AudioPosition.ZERO;
    private volatile AudioVelocity velocity = AudioVelocity.ZERO;
    private volatile AttenuationModel attenuation = AttenuationModel.NONE;
    private volatile RolloffModel rolloff = RolloffModel.DEFAULT;
    private volatile boolean looping;
    private volatile boolean relative;

    OpenALChannel(int pointer, AudioChannelId id, int bufferPointer) {
        this.pointer = pointer;
        this.id = id;
        this.bufferPointer = bufferPointer;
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
        AL10.alSourcef(pointer, AL10.AL_GAIN, volume);
        OpenALErrorChecker.checkAl("alSourcef(AL_GAIN)");
        this.volume = volume;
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
    }

    @Override
    public void setVelocity(AudioVelocity velocity) {
        AL10.alSource3f(pointer, AL10.AL_VELOCITY, velocity.x(), velocity.y(), velocity.z());
        OpenALErrorChecker.checkAl("alSource3f(AL_VELOCITY)");
        this.velocity = velocity;
    }

    @Override
    public void setAttenuation(AttenuationModel attenuation) {
        int model = switch (attenuation) {
            case NONE -> AL10.AL_NONE;
            case LINEAR -> AL11.AL_LINEAR_DISTANCE;
            case EXPONENTIAL -> AL11.AL_EXPONENT_DISTANCE;
            case INVERSE -> AL10.AL_INVERSE_DISTANCE;
        };
        AL10.alDistanceModel(model);
        OpenALErrorChecker.checkAl("alDistanceModel");
        this.attenuation = attenuation;
    }

    @Override
    public void setRolloff(RolloffModel rolloff) {
        AL10.alSourcef(pointer, AL10.AL_ROLLOFF_FACTOR, rolloff.factor());
        OpenALErrorChecker.checkAl("alSourcef(AL_ROLLOFF_FACTOR)");
        this.rolloff = rolloff;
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
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            AL10.alSourceStop(pointer);
            AL10.alDeleteSources(pointer);
            OpenALErrorChecker.checkAl("alDeleteSources");
        } finally {
            // Nothing else to release for a static source.
        }
    }
}
