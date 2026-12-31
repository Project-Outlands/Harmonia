package paulscode.sound;

import javax.sound.sampled.AudioFormat;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;

public class Library {
    protected ListenerData listener;
    protected HashMap<String, SoundBuffer> bufferMap;
    protected HashMap<String, Source> sourceMap;
    /**
     * Declared as {@link List} because that is the field descriptor the original Paulscode class has: bytecode
     * compiled against the original jars reads them with {@code Ljava/util/List;} and would fail to link against a
     * narrower type here.
     */
    protected List<Channel> streamingChannels;
    protected List<Channel> normalChannels;
    protected StreamThread streamThread;
    protected boolean reverseByteOrder;
    private MidiChannel midiChannel;

    public Library() throws SoundSystemException {
        listener = new ListenerData();
        bufferMap = new HashMap<>();
        sourceMap = new SynchronizedSourceMap();
        streamingChannels = new LinkedList<>();
        normalChannels = new LinkedList<>();
    }

    public void cleanup() {
        sourceMap.clear();
        bufferMap.clear();
        streamingChannels.clear();
        normalChannels.clear();
        midiChannel = null;
    }

    public void init() throws SoundSystemException {
    }

    public static boolean libraryCompatible() {
        return true;
    }

    protected Channel createChannel(int type) {
        Channel channel = new Channel(type);
        if (type == SoundSystemConfig.TYPE_STREAMING) {
            streamingChannels.add(channel);
        } else {
            normalChannels.add(channel);
        }
        return channel;
    }

    public boolean loadSound(FilenameURL filename) {
        return false;
    }

    public boolean loadSound(SoundBuffer buffer, String filename) {
        bufferMap.put(filename, buffer);
        return true;
    }

    public LinkedList<String> getAllLoadedFilenames() {
        return new LinkedList<>(bufferMap.keySet());
    }

    public LinkedList<String> getAllSourcenames() {
        return new LinkedList<>(sourceMap.keySet());
    }

    public void unloadSound(String filename) {
        bufferMap.remove(filename);
    }

    public void rawDataStream(AudioFormat format, boolean priority, String sourcename,
                              float x, float y, float z, int attModel, float distOrRoll) {
        sourceMap.put(sourcename, new Source(format, priority, sourcename, x, y, z, attModel, distOrRoll));
    }

    public void newSource(boolean priority, boolean toStream, boolean toLoop, String sourcename,
                          FilenameURL filenameURL, float x, float y, float z, int attModel,
                          float distOrRoll) {
        sourceMap.put(sourcename, new Source(priority, toStream, toLoop, sourcename,
                filenameURL, null, x, y, z, attModel, distOrRoll, false));
    }

    public void quickPlay(boolean priority, boolean toStream, boolean toLoop, String sourcename,
                          FilenameURL filenameURL, float x, float y, float z, int attModel,
                          float distOrRoll, boolean temporary) {
        sourceMap.put(sourcename, new Source(priority, toStream, toLoop, sourcename,
                filenameURL, null, x, y, z, attModel, distOrRoll, temporary));
    }

    public void setTemporary(String sourcename, boolean temporary) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.setTemporary(temporary);
        }
    }

    public void setPosition(String sourcename, float x, float y, float z) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.position = new Vector3D(x, y, z);
        }
    }

    public void setPriority(String sourcename, boolean priority) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.setPriority(priority);
        }
    }

    public void setLooping(String sourcename, boolean looping) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.toLoop = looping;
        }
    }

    public void setAttenuation(String sourcename, int attModel) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.attModel = attModel;
        }
    }

    public void setDistOrRoll(String sourcename, float distOrRoll) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.distOrRoll = distOrRoll;
        }
    }

    public void setVelocity(String sourcename, float x, float y, float z) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.velocity = new Vector3D(x, y, z);
        }
    }

    public void setListenerVelocity(float x, float y, float z) {
        listener.setVelocity(x, y, z);
    }

    public void dopplerChanged() {
    }

    public float millisecondsPlayed(String sourcename) {
        Source source = sourceMap.get(sourcename);
        return source == null ? 0.0F : source.millisecondsPlayed();
    }

    public int feedRawAudioData(String sourcename, byte[] data) {
        Source source = sourceMap.get(sourcename);
        return source == null ? -1 : source.feedRawAudioData(source.channel, data);
    }

    public int feedRawAudioData(Source source, byte[] data) {
        return source == null ? -1 : source.feedRawAudioData(source.channel, data);
    }

    public void play(String sourcename) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.toPlay = true;
        }
    }

    public void play(Source source) {
        if (source != null) {
            source.toPlay = true;
        }
    }

    public void stop(String sourcename) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.toPlay = false;
        }
    }

    public void pause(String sourcename) {
    }

    public void rewind(String sourcename) {
    }

    public void flush(String sourcename) {
    }

    public void cull(String sourcename) {
    }

    public void activate(String sourcename) {
    }

    public void setMasterVolume(float volume) {
    }

    public void setVolume(String sourcename, float volume) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.sourceVolume = volume;
        }
    }

    public float getVolume(String sourcename) {
        Source source = sourceMap.get(sourcename);
        return source == null ? 0.0F : source.sourceVolume;
    }

    public void setPitch(String sourcename, float pitch) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.pitch = pitch;
        }
    }

    public float getPitch(String sourcename) {
        Source source = sourceMap.get(sourcename);
        return source == null ? 1.0F : source.getPitch();
    }

    public void moveListener(float x, float y, float z) {
        listener.position = new Vector3D(x, y, z);
    }

    public void setListenerPosition(float x, float y, float z) {
        listener.setPosition(x, y, z);
    }

    public void turnListener(float angle) {
        listener.setAngle(angle);
    }

    public void setListenerAngle(float angle) {
        listener.setAngle(angle);
    }

    public void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ) {
        listener.setOrientation(x, y, z, upX, upY, upZ);
    }

    public void setListenerData(ListenerData listener) {
        this.listener = listener;
    }

    public void copySources(HashMap<String, Source> sources) {
        sourceMap.putAll(sources);
    }

    /**
     * Drops a source from the library and releases what it holds, the way the original Paulscode library does.
     * Cleanup runs under THREAD_SYNC so it cannot race the compatibility ticker, which walks the same sources.
     */
    public void removeSource(String sourcename) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            Source source = sourceMap.remove(sourcename);
            if (source != null) {
                // Mark it before cleanup: the compatibility ticker may still hold the source and has to see that
                // whatever it was driving must stop.
                source.removed = true;
                source.cleanup();
            }
        }
    }

    public void removeTemporarySources() {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            for (String sourcename : new LinkedList<>(sourceMap.keySet())) {
                Source source = sourceMap.get(sourcename);
                if (source != null && source.temporary) {
                    removeSource(sourcename);
                }
            }
        }
    }

    public void replaySources() {
    }

    public void queueSound(String sourcename, FilenameURL filenameURL) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.queueSound(filenameURL);
        }
    }

    public void dequeueSound(String sourcename, String filename) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.dequeueSound(filename);
        }
    }

    public void fadeOut(String sourcename, FilenameURL filenameURL, long millis) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.fadeOut(filenameURL, millis);
        }
    }

    public void fadeOutIn(String sourcename, FilenameURL filenameURL, long outMillis, long inMillis) {
        Source source = sourceMap.get(sourcename);
        if (source != null) {
            source.fadeOutIn(filenameURL, outMillis, inMillis);
        }
    }

    public void checkFadeVolumes() {
    }

    public void loadMidi(boolean priority, String sourcename, FilenameURL filenameURL) {
        midiChannel = new MidiChannel(priority, sourcename, filenameURL);
    }

    public void unloadMidi() {
        if (midiChannel != null) {
            midiChannel.cleanup();
            midiChannel = null;
        }
    }

    public boolean midiSourcename(String sourcename) {
        return midiChannel != null && midiChannel.getSourcename().equals(sourcename);
    }

    public Source getSource(String sourcename) {
        return sourceMap.get(sourcename);
    }

    public MidiChannel getMidiChannel() {
        return midiChannel;
    }

    public void setMidiChannel(MidiChannel midiChannel) {
        this.midiChannel = midiChannel;
    }

    public void listenerMoved() {
    }

    public HashMap<String, Source> getSources() {
        return sourceMap;
    }

    public ListenerData getListenerData() {
        return listener;
    }

    public boolean reverseByteOrder() {
        return reverseByteOrder;
    }

    public static String getTitle() {
        return "Harmonia Legacy Library";
    }

    public static String getDescription() {
        return "Compatibility library backed by the Harmonia audio engine";
    }

    public String getClassName() {
        return getClass().getName();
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
