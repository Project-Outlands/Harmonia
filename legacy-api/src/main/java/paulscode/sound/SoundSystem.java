package paulscode.sound;

import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.audio.AudioBufferId;
import top.outlands.harmonia.api.audio.AudioSource;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.legacy.LegacyAudioBridge;
import top.outlands.harmonia.legacy.LegacyBridgeProvider;
import top.outlands.harmonia.legacy.LegacyBridges;
import top.outlands.harmonia.legacy.LegacyFormats;
import top.outlands.harmonia.legacy.LegacyPlaybackOptions;
import top.outlands.harmonia.legacy.LegacySourceBinding;

import javax.sound.sampled.AudioFormat;
import java.net.URL;
import java.util.LinkedList;
import java.util.Random;
import java.util.ServiceLoader;

public class SoundSystem {
    protected SoundSystemLogger logger;
    protected Library soundLibrary;
    protected LinkedList<CommandObject> commandQueue;
    protected CommandThread commandThread;
    public Random randomNumberGenerator;
    protected String className;

    private static SoundSystem lastInstance;
    private static SoundSystemException lastException;
    private volatile LegacyAudioBridge bridge;
    private volatile boolean compatibilityTickerRunning;
    private Thread compatibilityTicker;

    public SoundSystem() {
        this(loadDefaultBridge(), true);
    }

    public SoundSystem(Class libraryClass) throws SoundSystemException {
        this();
        init(libraryClass);
    }

    public SoundSystem(LegacyAudioBridge bridge) {
        this(bridge, false);
    }

    private SoundSystem(LegacyAudioBridge bridge, boolean autoInitialize) {
        this.bridge = bridge;
        logger = SoundSystemConfig.getLogger();
        if (logger == null) {
            logger = new SoundSystemLogger();
            SoundSystemConfig.setLogger(logger);
        }
        try {
            soundLibrary = new Library();
        } catch (SoundSystemException e) {
            throw new IllegalStateException(e);
        }
        commandQueue = new LinkedList<>();
        commandThread = new CommandThread(this);
        randomNumberGenerator = new Random();
        className = getClass().getName();
        lastInstance = this;
        startCompatibilityTicker();
        if (autoInitialize) {
            initialize();
        }
    }

    protected void linkDefaultLibrariesAndCodecs() {
        if (SoundSystemConfig.getLibraries() == null) {
            try {
                SoundSystemConfig.addLibrary(Library.class);
            } catch (SoundSystemException e) {
                logger.errorMessage(className, e.getMessage(), 0);
            }
        }
        try {
            SoundSystemConfig.setCodec("wav", paulscode.sound.codecs.CodecWav.class);
            SoundSystemConfig.setCodec("ogg", paulscode.sound.codecs.CodecJOrbis.class);
        } catch (SoundSystemException e) {
            logger.errorMessage(className, e.getMessage(), 0);
        }
    }

    protected void init(Class libraryClass) throws SoundSystemException {
        if (bridge == null) {
            throw new SoundSystemException("No LegacyAudioBridge provider is available", SoundSystemException.LIBRARY_NULL);
        }
        if (libraryClass != null) {
            SoundSystemConfig.addLibrary(libraryClass);
        }
        linkDefaultLibrariesAndCodecs();
        if (!bridge.isInitialized()) {
            bridge.initialize();
        }
    }

    public void initialize() {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            if (bridge != null && bridge.isInitialized()) {
                return;
            }
            try {
                init(currentLibrary());
            } catch (SoundSystemException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    public AudioEngine getAudioEngine() {
        return requireBridge().engine();
    }

    public void cleanup() {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            compatibilityTickerRunning = false;
            if (compatibilityTicker != null) {
                compatibilityTicker.interrupt();
            }
            if (bridge != null) {
                bridge.close();
            }
            if (soundLibrary != null) {
                soundLibrary.cleanup();
            }
            interruptCommandThread();
        }
    }

    public void interruptCommandThread() {
        if (commandThread != null) {
            commandThread.kill();
        }
    }

    public void loadSound(String filename) {
        loadSound(new FilenameURL(filename));
    }

    public void loadSound(URL url, String filename) {
        loadSound(new FilenameURL(url, filename));
    }

    private void loadSound(FilenameURL filename) {
        try {
            AudioBuffer buffer = requireBridge().loadStatic(filename);
            soundLibrary.loadSound(toSoundBuffer(buffer), filename.getFilename());
        } catch (Exception e) {
            error(e);
        }
    }

    public void loadSound(byte[] audioData, AudioFormat audioFormat, String filename) {
        soundLibrary.loadSound(new SoundBuffer(audioData, audioFormat), filename);
    }

    public void unloadSound(String filename) {
        soundLibrary.unloadSound(filename);
    }

    public void queueSound(String sourcename, String filename) {
        soundLibrary.queueSound(sourcename, new FilenameURL(filename));
    }

    public void queueSound(String sourcename, URL url, String filename) {
        soundLibrary.queueSound(sourcename, new FilenameURL(url, filename));
    }

    public void dequeueSound(String sourcename, String filename) {
        soundLibrary.dequeueSound(sourcename, filename);
    }

    public void fadeOut(String sourcename, String filename, long millis) {
        soundLibrary.fadeOut(sourcename, new FilenameURL(filename), millis);
    }

    public void fadeOut(String sourcename, URL url, String filename, long millis) {
        soundLibrary.fadeOut(sourcename, new FilenameURL(url, filename), millis);
    }

    public void fadeOutIn(String sourcename, String filename, long outMillis, long inMillis) {
        soundLibrary.fadeOutIn(sourcename, new FilenameURL(filename), outMillis, inMillis);
    }

    public void fadeOutIn(String sourcename, URL url, String filename, long outMillis, long inMillis) {
        soundLibrary.fadeOutIn(sourcename, new FilenameURL(url, filename), outMillis, inMillis);
    }

    public void checkFadeVolumes() {
        soundLibrary.checkFadeVolumes();
    }

    public void backgroundMusic(String sourcename, String filename, boolean toLoop) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            newStreamingSource(false, sourcename, filename, toLoop, 0.0F, 0.0F, 0.0F,
                    SoundSystemConfig.getDefaultAttenuation(), SoundSystemConfig.getDefaultRolloff());
            play(sourcename);
        }
    }

    public void backgroundMusic(String sourcename, URL url, String filename, boolean toLoop) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            newStreamingSource(false, sourcename, url, filename, toLoop, 0.0F, 0.0F, 0.0F,
                    SoundSystemConfig.getDefaultAttenuation(), SoundSystemConfig.getDefaultRolloff());
            play(sourcename);
        }
    }

    public void newSource(boolean priority, String sourcename, String filename, boolean toLoop,
                          float x, float y, float z, int attModel, float distOrRoll) {
        newSource(priority, sourcename, new FilenameURL(filename), false, toLoop, x, y, z, attModel, distOrRoll, false);
    }

    public void newSource(boolean priority, String sourcename, URL url, String filename, boolean toLoop,
                          float x, float y, float z, int attModel, float distOrRoll) {
        newSource(priority, sourcename, new FilenameURL(url, filename), false, toLoop, x, y, z, attModel, distOrRoll, false);
    }

    public void newStreamingSource(boolean priority, String sourcename, String filename, boolean toLoop,
                                   float x, float y, float z, int attModel, float distOrRoll) {
        newSource(priority, sourcename, new FilenameURL(filename), true, toLoop, x, y, z, attModel, distOrRoll, false);
    }

    public void newStreamingSource(boolean priority, String sourcename, URL url, String filename, boolean toLoop,
                                   float x, float y, float z, int attModel, float distOrRoll) {
        newSource(priority, sourcename, new FilenameURL(url, filename), true, toLoop, x, y, z, attModel, distOrRoll, false);
    }

    private void newSource(boolean priority, String sourcename, FilenameURL filename, boolean toStream,
                           boolean toLoop, float x, float y, float z, int attModel, float distOrRoll,
                           boolean temporary) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            Source source = new Source(priority, toStream, toLoop, sourcename, filename, null,
                    x, y, z, attModel, distOrRoll, temporary);
            source.soundSystem = this;
            soundLibrary.getSources().put(sourcename, source);
        }
    }

    public void rawDataStream(AudioFormat audioFormat, boolean priority, String sourcename,
                              float x, float y, float z, int attModel, float distOrRoll) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            Source source = new Source(audioFormat, priority, sourcename, x, y, z, attModel, distOrRoll);
            source.soundSystem = this;
            soundLibrary.getSources().put(sourcename, source);
            try {
                PlaybackHandle handle = requireBridge().openRawStream(
                        LegacyFormats.toPcmFormat(audioFormat),
                        options(source)
                );
                source.attach(handle, requireBridge().engineSource(handle));
            } catch (Exception e) {
                error(e);
            }
        }
    }

    public String quickPlay(boolean priority, String filename, boolean toLoop, float x, float y, float z,
                            int attModel, float distOrRoll) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            String sourcename = "quickplay-" + randomNumberGenerator.nextInt();
            newSource(priority, sourcename, new FilenameURL(filename), false, toLoop, x, y, z, attModel, distOrRoll, true);
            play(sourcename);
            return sourcename;
        }
    }

    public String quickPlay(boolean priority, URL url, String filename, boolean toLoop, float x, float y,
                            float z, int attModel, float distOrRoll) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            String sourcename = "quickplay-" + randomNumberGenerator.nextInt();
            newSource(priority, sourcename, new FilenameURL(url, filename), false, toLoop, x, y, z, attModel, distOrRoll, true);
            play(sourcename);
            return sourcename;
        }
    }

    public String quickStream(boolean priority, String filename, boolean toLoop, float x, float y, float z,
                              int attModel, float distOrRoll) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            String sourcename = "quickstream-" + randomNumberGenerator.nextInt();
            newSource(priority, sourcename, new FilenameURL(filename), true, toLoop, x, y, z, attModel, distOrRoll, true);
            play(sourcename);
            return sourcename;
        }
    }

    public String quickStream(boolean priority, URL url, String filename, boolean toLoop, float x, float y,
                              float z, int attModel, float distOrRoll) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            String sourcename = "quickstream-" + randomNumberGenerator.nextInt();
            newSource(priority, sourcename, new FilenameURL(url, filename), true, toLoop, x, y, z, attModel, distOrRoll, true);
            play(sourcename);
            return sourcename;
        }
    }

    public void setPosition(String sourcename, float x, float y, float z) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null) {
            source.position = new Vector3D(x, y, z);
            if (source.playbackHandle() != null) {
                requireBridge().setPosition(source.playbackHandle(), x, y, z);
            }
        }
    }

    public void setVolume(String sourcename, float volume) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null) {
            source.sourceVolume = volume;
            if (source.playbackHandle() != null) {
                requireBridge().setVolume(source.playbackHandle(), volume);
            }
        }
    }

    public float getVolume(String sourcename) {
        Source source = soundLibrary.getSource(sourcename);
        if (source == null) {
            return 0.0F;
        }
        return source.playbackHandle() == null ? source.sourceVolume : requireBridge().getVolume(source.playbackHandle());
    }

    public void setPitch(String sourcename, float pitch) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null) {
            source.pitch = pitch;
            if (source.playbackHandle() != null) {
                requireBridge().setPitch(source.playbackHandle(), pitch);
            }
        }
    }

    public float getPitch(String sourcename) {
        Source source = soundLibrary.getSource(sourcename);
        if (source == null) {
            return 1.0F;
        }
        return source.playbackHandle() == null ? source.getPitch() : requireBridge().getPitch(source.playbackHandle());
    }

    public void setPriority(String sourcename, boolean priority) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null) {
            source.setPriority(priority);
        }
    }

    public void setLooping(String sourcename, boolean looping) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null) {
            source.toLoop = looping;
            if (source.playbackHandle() != null) {
                requireBridge().setLooping(source.playbackHandle(), looping);
            }
        }
    }

    public void setAttenuation(String sourcename, int attModel) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null) {
            source.attModel = attModel;
            if (source.playbackHandle() != null) {
                requireBridge().setAttenuation(source.playbackHandle(), attModel);
            }
        }
    }

    public void setDistOrRoll(String sourcename, float distOrRoll) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null) {
            source.distOrRoll = distOrRoll;
            if (source.playbackHandle() != null) {
                requireBridge().setDistOrRoll(source.playbackHandle(), distOrRoll);
            }
        }
    }

    public void changeDopplerFactor(float factor) {
        requireBridge().changeDopplerFactor(factor);
    }

    public void changeDopplerVelocity(float velocity) {
        requireBridge().changeDopplerVelocity(velocity);
    }

    public void setVelocity(String sourcename, float x, float y, float z) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null) {
            source.velocity = new Vector3D(x, y, z);
            if (source.playbackHandle() != null) {
                requireBridge().setVelocity(source.playbackHandle(), x, y, z);
            }
        }
    }

    public void setListenerVelocity(float x, float y, float z) {
        soundLibrary.setListenerVelocity(x, y, z);
        requireBridge().setListenerVelocity(x, y, z);
    }

    public float millisecondsPlayed(String sourcename) {
        return soundLibrary.millisecondsPlayed(sourcename);
    }

    public void feedRawAudioData(String sourcename, byte[] data) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null && source.playbackHandle() != null) {
            requireBridge().feedRawAudioData(source.playbackHandle(), data);
        }
    }

    public void play(String sourcename) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            Source source = soundLibrary.getSource(sourcename);
            if (source == null) {
                return;
            }
            if (source.playbackHandle() == null) {
                startSource(source);
            } else {
                requireBridge().resume(source.playbackHandle());
            }
        }
    }

    public void pause(String sourcename) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            Source source = soundLibrary.getSource(sourcename);
            if (source != null && source.playbackHandle() != null) {
                requireBridge().pause(source.playbackHandle());
            }
        }
    }

    public void stop(String sourcename) {
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            Source source = soundLibrary.getSource(sourcename);
            if (source != null && source.playbackHandle() != null) {
                requireBridge().stop(source.playbackHandle());
                source.toPlay = false;
            }
        }
    }

    public void rewind(String sourcename) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null && source.playbackHandle() != null && source.audioSource() != null) {
            source.audioSource().seek(0);
        }
    }

    public void flush(String sourcename) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null && source.playbackHandle() != null) {
            requireBridge().finishRawInput(source.playbackHandle());
        }
    }

    public void cull(String sourcename) {
        stop(sourcename);
    }

    public void activate(String sourcename) {
        play(sourcename);
    }

    public void setTemporary(String sourcename, boolean temporary) {
        soundLibrary.setTemporary(sourcename, temporary);
    }

    public void removeSource(String sourcename) {
        Source source = soundLibrary.getSource(sourcename);
        if (source != null && source.playbackHandle() != null) {
            requireBridge().stop(source.playbackHandle());
        }
        soundLibrary.removeSource(sourcename);
    }

    public void moveListener(float x, float y, float z) {
        soundLibrary.moveListener(x, y, z);
        requireBridge().setListenerPosition(x, y, z);
    }

    public void setListenerPosition(float x, float y, float z) {
        soundLibrary.setListenerPosition(x, y, z);
        requireBridge().setListenerPosition(x, y, z);
    }

    public void turnListener(float angle) {
        soundLibrary.turnListener(angle);
    }

    public void setListenerAngle(float angle) {
        soundLibrary.setListenerAngle(angle);
    }

    public void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ) {
        soundLibrary.setListenerOrientation(x, y, z, upX, upY, upZ);
        requireBridge().setListenerOrientation(x, y, z, upX, upY, upZ);
    }

    public void setMasterVolume(float volume) {
        requireBridge().setMasterVolume(volume);
    }

    public float getMasterVolume() {
        return requireBridge().getMasterVolume();
    }

    public ListenerData getListenerData() {
        return soundLibrary.getListenerData();
    }

    public boolean switchLibrary(Class libraryClass) throws SoundSystemException {
        return newLibrary(libraryClass);
    }

    public boolean newLibrary(Class libraryClass) throws SoundSystemException {
        if (libraryClass == null) {
            throw new SoundSystemException("Parameter null in method 'newLibrary'", SoundSystemException.NULL_PARAMETER);
        }
        if (!Library.class.isAssignableFrom(libraryClass)) {
            throw new SoundSystemException("Class does not extend Library", SoundSystemException.CLASS_TYPE_MISMATCH);
        }
        return true;
    }

    protected void ManageSources() {
    }

    public boolean CommandQueue(CommandObject command) {
        if (command == null) {
            return false;
        }
        switch (command.Command) {
            case CommandObject.SET_VOLUME -> {
                if (command.stringArgs != null) setVolume(command.stringArgs[0], command.floatArgs[0]);
            }
            case CommandObject.SET_PITCH -> {
                if (command.stringArgs != null) setPitch(command.stringArgs[0], command.floatArgs[0]);
            }
            case CommandObject.SET_POSITION -> {
                if (command.stringArgs != null) setPosition(command.stringArgs[0], command.floatArgs[0], command.floatArgs[1], command.floatArgs[2]);
            }
            case CommandObject.SET_LOOPING -> {
                if (command.stringArgs != null) setLooping(command.stringArgs[0], command.boolArgs[0]);
            }
            case CommandObject.PLAY -> {
                if (command.stringArgs != null) play(command.stringArgs[0]);
            }
            case CommandObject.PAUSE -> {
                if (command.stringArgs != null) pause(command.stringArgs[0]);
            }
            case CommandObject.STOP -> {
                if (command.stringArgs != null) stop(command.stringArgs[0]);
            }
            case CommandObject.REMOVE_SOURCE -> {
                if (command.stringArgs != null) removeSource(command.stringArgs[0]);
            }
            case CommandObject.SET_MASTER_VOLUME -> setMasterVolume(command.floatArgs[0]);
            default -> {
                return false;
            }
        }
        return true;
    }

    public void removeTemporarySources() {
        soundLibrary.removeTemporarySources();
    }

    public boolean playing(String sourcename) {
        Source source = soundLibrary.getSource(sourcename);
        return source != null && source.playing();
    }

    public boolean playing() {
        return soundLibrary.getSources().values().stream().anyMatch(Source::playing);
    }

    public static boolean libraryCompatible(Class libraryClass) {
        return SoundSystemConfig.libraryCompatible(libraryClass);
    }

    public static Class currentLibrary() {
        return Library.class;
    }

    public static boolean initialized() {
        return lastInstance != null && lastInstance.bridge != null && lastInstance.bridge.isInitialized();
    }

    public static SoundSystemException getLastException() {
        return lastException;
    }

    public static void setException(SoundSystemException exception) {
        lastException = exception;
    }

    protected static void snooze(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    protected void message(String message, int indent) {
        logger.message(message, indent);
    }

    protected void importantMessage(String message, int indent) {
        logger.importantMessage(message, indent);
    }

    protected boolean errorCheck(boolean error, String message, int indent) {
        return logger.errorCheck(error, className, message, indent);
    }

    protected void errorMessage(String message, int indent) {
        logger.errorMessage(className, message, indent);
    }

    private void startCompatibilityTicker() {
        compatibilityTickerRunning = true;
        compatibilityTicker = new Thread(() -> {
            while (compatibilityTickerRunning) {
                try {
                    if (bridge != null && soundLibrary != null) {
                        synchronized (SoundSystemConfig.THREAD_SYNC) {
                            LegacySourceBinding.sync(soundLibrary.getSources(), bridge);
                            bridge.update();
                        }
                    }
                    Thread.sleep(50L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (RuntimeException e) {
                    logger.errorMessage(className, "Compatibility ticker failed: " + e.getMessage(), 0);
                }
            }
        }, "paulscode-compatibility-ticker");
        compatibilityTicker.setDaemon(true);
        compatibilityTicker.start();
    }

    private void startSource(Source source) {
        try {
            LegacyPlaybackOptions options = options(source);
            PlaybackHandle handle;
            if (source.rawDataStream) {
                handle = requireBridge().openRawStream(LegacyFormats.toPcmFormat(source.rawDataFormat), options);
            } else if (source.toStream) {
                handle = requireBridge().playStreaming(requireBridge().openStreaming(source.filenameURL), options);
            } else {
                handle = requireBridge().playStatic(requireBridge().loadStatic(source.filenameURL), options);
            }
            source.attach(handle, requireBridge().engineSource(handle));
            if (source.channel == null) {
                source.channel = new Channel(source.toStream ? SoundSystemConfig.TYPE_STREAMING : SoundSystemConfig.TYPE_NORMAL);
                source.channel.attachedSource = source;
            }
            source.toPlay = true;
        } catch (Exception e) {
            error(e);
        }
    }

    private LegacyPlaybackOptions options(Source source) {
        return new LegacyPlaybackOptions(
                source.toLoop,
                source.sourceVolume,
                source.getPitch(),
                source.position.x,
                source.position.y,
                source.position.z,
                source.attModel,
                source.distOrRoll,
                false,
                source.rawDataStream ? StreamingPolicy.DROP_OLDEST : StreamingPolicy.BLOCK
        );
    }

    private LegacyAudioBridge requireBridge() {
        if (bridge == null) {
            throw new IllegalStateException("LegacyAudioBridge is not available");
        }
        return bridge;
    }

    private static SoundBuffer toSoundBuffer(AudioBuffer buffer) {
        return new SoundBuffer(buffer.data(), LegacyFormats.toAudioFormat(buffer.format()));
    }

    private static LegacyAudioBridge loadDefaultBridge() {
        LegacyAudioBridge installed = LegacyBridges.getInstalled();
        if (installed != null) {
            return installed;
        }
        for (LegacyBridgeProvider provider : ServiceLoader.load(LegacyBridgeProvider.class)) {
            return provider.create();
        }
        return null;
    }

    private void error(Exception exception) {
        lastException = new SoundSystemException(exception.getMessage(), SoundSystemException.UNKNOWN_ERROR);
        lastException.initCause(exception);
        logger.errorMessage(className, exception.getMessage(), 0);
        logger.printStackTrace(exception, 1);
    }
}
