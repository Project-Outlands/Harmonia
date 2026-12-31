package paulscode.sound;

import top.outlands.harmonia.api.audio.AudioSource;
import top.outlands.harmonia.api.audio.PlaybackState;
import top.outlands.harmonia.api.playback.PlaybackHandle;

import javax.sound.sampled.AudioFormat;
import java.util.LinkedList;

public class Source {
    protected Class libraryType;
    public volatile boolean rawDataStream;
    public volatile AudioFormat rawDataFormat;
    public volatile boolean temporary;
    public volatile boolean removed;
    public volatile boolean priority;
    public volatile boolean toStream;
    public volatile boolean toLoop;
    public volatile boolean toPlay;
    public volatile String sourcename;
    public volatile FilenameURL filenameURL;
    public volatile Vector3D position;
    public volatile int attModel;
    public volatile float distOrRoll;
    public volatile Vector3D velocity;
    public volatile float gain;
    public volatile float sourceVolume;
    protected volatile float pitch;
    public volatile float distanceFromListener;
    public volatile Channel channel;
    public volatile SoundBuffer soundBuffer;
    protected ICodec codec;
    protected ICodec nextCodec;
    protected LinkedList<SoundBuffer> nextBuffers;
    protected LinkedList<FilenameURL> soundSequenceQueue;
    protected final Object soundSequenceLock = new Object();
    public volatile boolean preLoad;
    protected float fadeOutGain;
    protected float fadeInGain;
    protected long fadeOutMilis;
    protected long fadeInMilis;
    protected long lastFadeCheck;

    SoundSystem soundSystem;
    private volatile PlaybackHandle playbackHandle;
    private volatile AudioSource audioSource;

    public Source(boolean priority, boolean toStream, boolean toLoop, String sourcename,
                  FilenameURL filenameURL, SoundBuffer soundBuffer, float x, float y, float z,
                  int attModel, float distOrRoll, boolean temporary) {
        this.priority = priority;
        this.toStream = toStream;
        this.toLoop = toLoop;
        this.sourcename = sourcename;
        this.filenameURL = filenameURL;
        this.soundBuffer = soundBuffer;
        this.position = new Vector3D(x, y, z);
        this.velocity = new Vector3D();
        this.attModel = attModel;
        this.distOrRoll = distOrRoll;
        this.temporary = temporary;
        this.sourceVolume = 1.0F;
        this.gain = 1.0F;
        this.pitch = 1.0F;
        this.libraryType = getClass();
        this.nextBuffers = new LinkedList<>();
        this.soundSequenceQueue = new LinkedList<>();
    }

    public Source(Source source, SoundBuffer soundBuffer) {
        this(source.priority, source.toStream, source.toLoop, source.sourcename,
                source.filenameURL, soundBuffer, source.position.x, source.position.y,
                source.position.z, source.attModel, source.distOrRoll, source.temporary);
        this.velocity = source.velocity.clone();
        this.sourceVolume = source.sourceVolume;
        this.pitch = source.pitch;
        this.preLoad = source.preLoad;
    }

    public Source(AudioFormat rawDataFormat, boolean priority, String sourcename,
                  float x, float y, float z, int attModel, float distOrRoll) {
        this(priority, true, false, sourcename, null, null, x, y, z, attModel, distOrRoll, false);
        this.rawDataStream = true;
        this.rawDataFormat = rawDataFormat;
    }

    public void cleanup() {
        removed = true;
        if (audioSource != null) {
            audioSource = null;
        }
        playbackHandle = null;
        channel = null;
        soundBuffer = null;
        filenameURL = null;
        nextBuffers = null;
        soundSequenceQueue = null;
    }

    public void queueSound(FilenameURL filenameURL) {
        synchronized (soundSequenceLock) {
            soundSequenceQueue.add(filenameURL);
        }
    }

    public void dequeueSound(String filename) {
        synchronized (soundSequenceLock) {
            soundSequenceQueue.removeIf(value -> value != null && value.getFilename().equals(filename));
        }
    }

    public void fadeOut(FilenameURL filenameURL, long millis) {
        fadeOutMilis = millis;
        this.filenameURL = filenameURL;
    }

    public void fadeOutIn(FilenameURL filenameURL, long outMillis, long inMillis) {
        fadeOutMilis = outMillis;
        fadeInMilis = inMillis;
        this.filenameURL = filenameURL;
    }

    public boolean checkFadeOut() {
        return false;
    }

    public boolean incrementSoundSequence() {
        return false;
    }

    public boolean readBuffersFromNextSoundInSequence() {
        return false;
    }

    public int getSoundSequenceQueueSize() {
        synchronized (soundSequenceLock) {
            return soundSequenceQueue == null ? 0 : soundSequenceQueue.size();
        }
    }

    public void setTemporary(boolean temporary) {
        this.temporary = temporary;
    }

    public void listenerMoved() {
    }

    public void setPosition(float x, float y, float z) {
        position = new Vector3D(x, y, z);
        if (playbackHandle != null && soundSystem != null) {
            soundSystem.setPosition(sourcename, x, y, z);
        }
    }

    public void positionChanged() {
    }

    public void setPriority(boolean priority) {
        this.priority = priority;
        if (playbackHandle != null && soundSystem != null) {
            soundSystem.setPriority(sourcename, priority);
        }
    }

    public void setLooping(boolean looping) {
        toLoop = looping;
        if (playbackHandle != null && soundSystem != null) {
            soundSystem.setLooping(sourcename, looping);
        }
    }

    public void setAttenuation(int attModel) {
        this.attModel = attModel;
        if (playbackHandle != null && soundSystem != null) {
            soundSystem.setAttenuation(sourcename, attModel);
        }
    }

    public void setDistOrRoll(float distOrRoll) {
        this.distOrRoll = distOrRoll;
        if (playbackHandle != null && soundSystem != null) {
            soundSystem.setDistOrRoll(sourcename, distOrRoll);
        }
    }

    public void setVelocity(float x, float y, float z) {
        velocity = new Vector3D(x, y, z);
        if (playbackHandle != null && soundSystem != null) {
            soundSystem.setVelocity(sourcename, x, y, z);
        }
    }

    public float getDistanceFromListener() {
        if (soundSystem == null) {
            return 0.0F;
        }
        Vector3D listenerPosition = soundSystem.getListenerData().position;
        return new Vector3D().subtract(position, listenerPosition).length();
    }

    public void setPitch(float pitch) {
        this.pitch = pitch;
        if (playbackHandle != null && soundSystem != null) {
            soundSystem.setPitch(sourcename, pitch);
        }
    }

    public float getPitch() {
        return pitch;
    }

    public boolean reverseByteOrder() {
        return false;
    }

    public void changeSource(boolean priority, boolean toStream, boolean toLoop, String sourcename,
                             FilenameURL filenameURL, SoundBuffer soundBuffer, float x, float y,
                             float z, int attModel, float distOrRoll, boolean temporary) {
        this.priority = priority;
        this.toStream = toStream;
        this.toLoop = toLoop;
        this.sourcename = sourcename;
        this.filenameURL = filenameURL;
        this.soundBuffer = soundBuffer;
        this.position = new Vector3D(x, y, z);
        this.attModel = attModel;
        this.distOrRoll = distOrRoll;
        this.temporary = temporary;
    }

    public int feedRawAudioData(Channel channel, byte[] data) {
        if (soundSystem == null || playbackHandle == null) {
            return -1;
        }
        soundSystem.feedRawAudioData(sourcename, data);
        return data.length;
    }

    public void play(Channel channel) {
        this.channel = channel;
        channel.attachedSource = this;
        if (soundSystem != null) {
            soundSystem.play(sourcename);
        }
    }

    public boolean stream() {
        return toStream;
    }

    public boolean preLoad() {
        return preLoad;
    }

    public void pause() {
        if (soundSystem != null) {
            soundSystem.pause(sourcename);
        }
    }

    public void stop() {
        if (soundSystem != null) {
            soundSystem.stop(sourcename);
        }
    }

    public void rewind() {
        if (soundSystem != null) {
            soundSystem.rewind(sourcename);
        }
    }

    public void flush() {
        if (soundSystem != null) {
            soundSystem.flush(sourcename);
        }
    }

    public void cull() {
        if (soundSystem != null) {
            soundSystem.cull(sourcename);
        }
    }

    public void activate() {
        if (soundSystem != null) {
            soundSystem.activate(sourcename);
        }
    }

    public boolean active() {
        return !removed;
    }

    public boolean playing() {
        return !removed && audioSource != null && audioSource.state() == PlaybackState.PLAYING;
    }

    public boolean stopped() {
        return removed || audioSource == null || audioSource.state() == PlaybackState.STOPPED;
    }

    public boolean paused() {
        return !removed && audioSource != null && audioSource.state() == PlaybackState.PAUSED;
    }

    public float millisecondsPlayed() {
        return 0.0F;
    }

    public String getClassName() {
        return getClass().getName();
    }

    void attach(PlaybackHandle handle, AudioSource audioSource) {
        this.playbackHandle = handle;
        this.audioSource = audioSource;
    }

    /**
     * Forgets the engine source this was driving, without removing the source from the library. A stopped source
     * keeps its name and settings so that playing it again starts a new engine source, the way Paulscode replays a
     * stopped source.
     */
    public void detach() {
        playbackHandle = null;
        audioSource = null;
    }

    public PlaybackHandle playbackHandle() {
        return playbackHandle;
    }

    AudioSource audioSource() {
        return audioSource;
    }

    protected void message(String message) {
    }

    protected void importantMessage(String message) {
    }

    protected boolean errorCheck(boolean error, String message) {
        return error;
    }

    protected void errorMessage(String message) {
    }

    protected void printStackTrace(Exception exception) {
    }
}
