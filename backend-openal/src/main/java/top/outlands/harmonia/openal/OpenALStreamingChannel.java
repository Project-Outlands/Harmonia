package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.spi.backend.BackendStreamingChannel;

import java.util.ArrayDeque;
import java.util.Arrays;

public final class OpenALStreamingChannel implements BackendStreamingChannel, OpenALListener.Channel {
    private final int source;
    private final AudioChannelId id;
    private final PcmFormat format;
    private final int bufferSize;
    private final int bufferCount;
    private final OpenALListener listener;
    private final ArrayDeque<Integer> freeBuffers = new ArrayDeque<>();
    private final ArrayDeque<Integer> queuedBuffers = new ArrayDeque<>();
    private volatile boolean closed;
    private volatile boolean everPlayed;
    private float volume = 1.0F;
    private float pitch = 1.0F;
    private AudioPosition position = AudioPosition.ZERO;
    private AudioVelocity velocity = AudioVelocity.ZERO;
    private AttenuationModel attenuation = AttenuationModel.NONE;
    private RolloffModel rolloff = RolloffModel.DEFAULT;
    private boolean looping;
    private boolean relative;

    public OpenALStreamingChannel(
            int source,
            AudioChannelId id,
            PcmFormat format,
            int bufferSize,
            int bufferCount,
            OpenALListener listener
    ) {
        this.source = source;
        this.id = id;
        this.format = format;
        this.bufferSize = bufferSize;
        this.bufferCount = bufferCount;
        this.listener = listener;
        int[] buffers = new int[bufferCount];
        AL10.alGenBuffers(buffers);
        OpenALErrorChecker.checkAl("alGenBuffers");
        for (int buffer : buffers) {
            freeBuffers.add(buffer);
        }
        listener.register(this);
    }

    int pointer() {
        return source;
    }

    @Override
    public AudioChannelId id() {
        return id;
    }

    @Override
    public int bufferSize() {
        return bufferSize;
    }

    @Override
    public int bufferCount() {
        return bufferCount;
    }

    @Override
    public int queuedBuffers() {
        return queuedBuffers.size();
    }

    @Override
    public int queue(byte[] pcmData, int offset, int length) {
        if (closed) {
            return 0;
        }
        if (length <= 0 || length > bufferSize || length % format.bytesPerFrame() != 0) {
            throw new IllegalArgumentException("Invalid streaming PCM chunk size: " + length);
        }
        if (offset < 0 || offset + length > pcmData.length) {
            throw new IndexOutOfBoundsException("Invalid PCM byte range");
        }
        Integer buffer = freeBuffers.pollFirst();
        if (buffer == null) {
            return 0;
        }
        byte[] chunk = Arrays.copyOfRange(pcmData, offset, offset + length);
        OpenALPcm.upload(buffer, chunk, format);
        AL10.alSourceQueueBuffers(source, buffer);
        OpenALErrorChecker.checkAl("alSourceQueueBuffers");
        queuedBuffers.addLast(buffer);
        return length;
    }

    @Override
    public int processedBuffers() {
        int processed = 0;
        while (AL10.alGetSourcei(source, AL10.AL_BUFFERS_PROCESSED) > 0) {
            int buffer = AL10.alSourceUnqueueBuffers(source);
            OpenALErrorChecker.checkAl("alSourceUnqueueBuffers");
            queuedBuffers.remove(buffer);
            freeBuffers.addLast(buffer);
            processed++;
        }
        return processed;
    }

    @Override
    public long playedBytes() {
        int offset = AL10.alGetSourcei(source, AL11.AL_BYTE_OFFSET);
        if (AL10.alGetError() != AL10.AL_NO_ERROR) {
            // A device that does not report its position. The error is cleared here so that it is not mistaken
            // for a failed queue or playback call later on.
            return 0;
        }
        return Math.max(0, offset);
    }

    @Override
    public boolean hasUnderrun() {
        return everPlayed && queuedBuffers.isEmpty();
    }

    @Override
    public void flush() {
        AL10.alSourceStop(source);
        AL10.alSourceRewind(source);
        AL10.alSourcei(source, AL10.AL_BUFFER, 0);
        OpenALErrorChecker.checkAl("flush");
        freeBuffers.addAll(queuedBuffers);
        queuedBuffers.clear();
    }

    @Override
    public void play() {
        if (!queuedBuffers.isEmpty()) {
            AL10.alSourcePlay(source);
            OpenALErrorChecker.checkAl("alSourcePlay");
            everPlayed = true;
        }
    }

    @Override
    public void pause() {
        AL10.alSourcePause(source);
        OpenALErrorChecker.checkAl("alSourcePause");
    }

    @Override
    public void stop() {
        AL10.alSourceStop(source);
        OpenALErrorChecker.checkAl("alSourceStop");
    }

    @Override
    public void rewind() {
        AL10.alSourceRewind(source);
        OpenALErrorChecker.checkAl("alSourceRewind");
    }

    @Override
    public boolean playing() {
        return AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_PLAYING;
    }

    @Override
    public void setVolume(float volume) {
        this.volume = volume;
        applyGain();
    }

    @Override
    public void setPitch(float pitch) {
        AL10.alSourcef(source, AL10.AL_PITCH, pitch);
        OpenALErrorChecker.checkAl("alSourcef(AL_PITCH)");
        this.pitch = pitch;
    }

    @Override
    public void setPosition(AudioPosition position) {
        AL10.alSource3f(source, AL10.AL_POSITION, position.x(), position.y(), position.z());
        OpenALErrorChecker.checkAl("alSource3f(AL_POSITION)");
        this.position = position;
        applyGain();
    }

    @Override
    public void setVelocity(AudioVelocity velocity) {
        AL10.alSource3f(source, AL10.AL_VELOCITY, velocity.x(), velocity.y(), velocity.z());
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

    /**
     * Records the requested flag without touching OpenAL. A queued (streaming) source cannot loop in OpenAL: with
     * AL_LOOPING set it reports no processed buffers and rejects alSourceUnqueueBuffers, so the queue would stall
     * and never recycle a buffer. StreamSession loops decoded streams by re-feeding PCM instead.
     */
    @Override
    public void setLooping(boolean looping) {
        this.looping = looping;
    }

    @Override
    public void setRelative(boolean relative) {
        AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, relative ? AL10.AL_TRUE : AL10.AL_FALSE);
        OpenALErrorChecker.checkAl("alSourcei(AL_SOURCE_RELATIVE)");
        this.relative = relative;
        applyGain();
    }

    @Override
    public void listenerMoved() {
        applyGain();
    }

    private void applyGain() {
        OpenALDistance.applyGain(source, volume, listener.position(), position, attenuation, rolloff, relative);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        listener.unregister(this);
        try {
            AL10.alSourceStop(source);
            AL10.alSourcei(source, AL10.AL_BUFFER, 0);
            AL10.alDeleteSources(source);
            int[] buffers = new int[freeBuffers.size() + queuedBuffers.size()];
            int index = 0;
            for (int buffer : freeBuffers) {
                buffers[index++] = buffer;
            }
            for (int buffer : queuedBuffers) {
                buffers[index++] = buffer;
            }
            if (buffers.length > 0) {
                AL10.alDeleteBuffers(buffers);
            }
            OpenALErrorChecker.checkAl("closeStreamingChannel");
        } finally {
            freeBuffers.clear();
            queuedBuffers.clear();
        }
    }
}
