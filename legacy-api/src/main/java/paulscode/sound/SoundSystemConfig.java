package paulscode.sound;

import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

public class SoundSystemConfig {
    public static final Object THREAD_SYNC = new Object();
    public static final int TYPE_NORMAL = 0;
    public static final int TYPE_STREAMING = 1;
    public static final int ATTENUATION_NONE = 0;
    public static final int ATTENUATION_ROLLOFF = 1;
    public static final int ATTENUATION_LINEAR = 2;
    public static String EXTENSION_MIDI = ".*[mM][iI][dD][iI]?$";
    public static String PREFIX_URL = "^[hH][tT][tT][pP]://.*";

    private static SoundSystemLogger logger;
    private static LinkedList<Class> libraries;
    private static final LinkedList<Codec> codecs = new LinkedList<>();
    private static final LinkedList<IStreamListener> streamListeners = new LinkedList<>();
    private static final Object streamListenersLock = new Object();

    private static int numberNormalChannels = 28;
    private static int numberStreamingChannels = 4;
    private static float masterGain = 1.0F;
    private static int defaultAttenuationModel = ATTENUATION_ROLLOFF;
    private static float defaultRolloffFactor = 0.03F;
    private static float dopplerFactor = 0.0F;
    private static float dopplerVelocity = 1.0F;
    private static float defaultFadeDistance = 1000.0F;
    private static String soundFilesPackage = "Sounds/";
    private static int streamingBufferSize = 131072;
    private static int numberStreamingBuffers = 3;
    private static boolean streamQueueFormatsMatch = false;
    private static int maxFileSize = 268435456;
    private static int fileChunkSize = 1048576;
    private static boolean midiCodec;
    private static String overrideMIDISynthesizer = "";

    public SoundSystemConfig() {
    }

    public static void addLibrary(Class libraryClass) throws SoundSystemException {
        if (libraryClass == null) {
            throw new SoundSystemException("Parameter null in method 'addLibrary'", SoundSystemException.NULL_PARAMETER);
        }
        if (!Library.class.isAssignableFrom(libraryClass)) {
            throw new SoundSystemException("Class does not extend Library", SoundSystemException.CLASS_TYPE_MISMATCH);
        }
        if (libraries == null) {
            libraries = new LinkedList<>();
        }
        if (!libraries.contains(libraryClass)) {
            libraries.add(libraryClass);
        }
    }

    public static void removeLibrary(Class libraryClass) throws SoundSystemException {
        if (libraries != null && libraryClass != null) {
            libraries.remove(libraryClass);
        }
    }

    public static LinkedList<Class> getLibraries() {
        return libraries;
    }

    public static boolean libraryCompatible(Class libraryClass) {
        if (libraryClass == null || !Library.class.isAssignableFrom(libraryClass)) {
            return false;
        }
        Object result = runMethod(libraryClass, "libraryCompatible", new Class[0], new Object[0]);
        return result instanceof Boolean value && value;
    }

    public static String getLibraryTitle(Class libraryClass) {
        Object result = runMethod(libraryClass, "getTitle", new Class[0], new Object[0]);
        return result instanceof String value ? value : null;
    }

    public static String getLibraryDescription(Class libraryClass) {
        Object result = runMethod(libraryClass, "getDescription", new Class[0], new Object[0]);
        return result instanceof String value ? value : null;
    }

    public static boolean reverseByteOrder(Class libraryClass) {
        Object result = runMethod(libraryClass, "reverseByteOrder", new Class[0], new Object[0]);
        return result instanceof Boolean value && value;
    }

    public static void setLogger(SoundSystemLogger value) {
        logger = value;
    }

    public static SoundSystemLogger getLogger() {
        return logger;
    }

    public static synchronized void setNumberNormalChannels(int value) {
        numberNormalChannels = value;
    }

    public static synchronized int getNumberNormalChannels() {
        return numberNormalChannels;
    }

    public static synchronized void setNumberStreamingChannels(int value) {
        numberStreamingChannels = value;
    }

    public static synchronized int getNumberStreamingChannels() {
        return numberStreamingChannels;
    }

    public static synchronized void setMasterGain(float value) {
        masterGain = value;
    }

    public static synchronized float getMasterGain() {
        return masterGain;
    }

    public static synchronized void setDefaultAttenuation(int value) {
        defaultAttenuationModel = value;
    }

    public static synchronized int getDefaultAttenuation() {
        return defaultAttenuationModel;
    }

    public static synchronized void setDefaultRolloff(float value) {
        defaultRolloffFactor = value;
    }

    public static synchronized float getDopplerFactor() {
        return dopplerFactor;
    }

    public static synchronized void setDopplerFactor(float value) {
        dopplerFactor = value;
    }

    public static synchronized float getDopplerVelocity() {
        return dopplerVelocity;
    }

    public static synchronized void setDopplerVelocity(float value) {
        dopplerVelocity = value;
    }

    public static synchronized float getDefaultRolloff() {
        return defaultRolloffFactor;
    }

    public static synchronized void setDefaultFadeDistance(float value) {
        defaultFadeDistance = value;
    }

    public static synchronized float getDefaultFadeDistance() {
        return defaultFadeDistance;
    }

    public static synchronized void setSoundFilesPackage(String value) {
        soundFilesPackage = value;
    }

    public static synchronized String getSoundFilesPackage() {
        return soundFilesPackage;
    }

    public static synchronized void setStreamingBufferSize(int value) {
        streamingBufferSize = value;
    }

    public static synchronized int getStreamingBufferSize() {
        return streamingBufferSize;
    }

    public static synchronized void setNumberStreamingBuffers(int value) {
        numberStreamingBuffers = value;
    }

    public static synchronized int getNumberStreamingBuffers() {
        return numberStreamingBuffers;
    }

    public static synchronized void setStreamQueueFormatsMatch(boolean value) {
        streamQueueFormatsMatch = value;
    }

    public static synchronized boolean getStreamQueueFormatsMatch() {
        return streamQueueFormatsMatch;
    }

    public static synchronized void setMaxFileSize(int value) {
        maxFileSize = value;
    }

    public static synchronized int getMaxFileSize() {
        return maxFileSize;
    }

    public static synchronized void setFileChunkSize(int value) {
        fileChunkSize = value;
    }

    public static synchronized int getFileChunkSize() {
        return fileChunkSize;
    }

    public static synchronized String getOverrideMIDISynthesizer() {
        return overrideMIDISynthesizer;
    }

    public static synchronized void setOverrideMIDISynthesizer(String value) {
        overrideMIDISynthesizer = value;
    }

    public static synchronized void setCodec(String extension, Class iCodecClass) throws SoundSystemException {
        if (extension == null) {
            throw new SoundSystemException("Parameter 'extension' null in method 'setCodec'", SoundSystemException.NULL_PARAMETER);
        }
        if (iCodecClass == null) {
            throw new SoundSystemException("Parameter 'iCodecClass' null in method 'setCodec'", SoundSystemException.NULL_PARAMETER);
        }
        if (!ICodec.class.isAssignableFrom(iCodecClass)) {
            throw new SoundSystemException("Class does not implement ICodec", SoundSystemException.CLASS_TYPE_MISMATCH);
        }
        String regex = extensionRegex(extension);
        codecs.removeIf(codec -> codec.extensionRegX.equals(regex));
        codecs.add(new Codec(regex, iCodecClass));
        if (extension.matches(EXTENSION_MIDI)) {
            midiCodec = true;
        }
    }

    public static synchronized ICodec getCodec(String filename) {
        for (Codec codec : codecs) {
            if (filename != null && filename.matches(codec.extensionRegX)) {
                return codec.getInstance();
            }
        }
        return null;
    }

    /**
     * The codec class registered for a filename, or null when none matches. Unlike {@link #getCodec(String)} this
     * does not instantiate the codec, so callers that only need to know which codec was registered (to tell the
     * Paulscode defaults apart from one a mod registered) do not pay for constructing it.
     */
    public static synchronized Class getCodecClass(String filename) {
        for (Codec codec : codecs) {
            if (filename != null && filename.matches(codec.extensionRegX)) {
                return codec.iCodecClass;
            }
        }
        return null;
    }

    public static boolean midiCodec() {
        return midiCodec;
    }

    public static void addStreamListener(IStreamListener listener) {
        synchronized (streamListenersLock) {
            if (!streamListeners.contains(listener)) {
                streamListeners.add(listener);
            }
        }
    }

    public static void removeStreamListener(IStreamListener listener) {
        synchronized (streamListenersLock) {
            streamListeners.remove(listener);
        }
    }

    public static void notifyEOS(String sourcename, int queueSize) {
        Thread notifier = new Thread(() -> {
            synchronized (streamListenersLock) {
                for (IStreamListener listener : List.copyOf(streamListeners)) {
                    listener.endOfStream(sourcename, queueSize);
                }
            }
        }, "paulscode-eos-notifier");
        notifier.setDaemon(true);
        notifier.start();
    }

    private static String extensionRegex(String extension) {
        if (extension == null || extension.isEmpty()) {
            return "";
        }
        StringBuilder regex = new StringBuilder(".*");
        for (int i = 0; i < extension.length(); i++) {
            String character = extension.substring(i, i + 1);
            regex.append('[')
                    .append(character.toLowerCase(Locale.ENGLISH))
                    .append(character.toUpperCase(Locale.ENGLISH))
                    .append(']');
        }
        return regex.append('$').toString();
    }

    private static Object runMethod(Class type, String method, Class[] parameterTypes, Object[] arguments) {
        if (type == null) {
            return null;
        }
        try {
            return type.getMethod(method, parameterTypes).invoke(null, arguments);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (logger != null) {
                logger.errorMessage("SoundSystemConfig", "Reflection failed for " + method, 0);
            }
            return null;
        }
    }

    /**
     * Package-private with public members, as in the original Paulscode class: code in this package compiled
     * against the original jars refers to it by those names.
     */
    static class Codec {
        public final String extensionRegX;
        public final Class iCodecClass;

        public Codec(String extensionRegX, Class iCodecClass) {
            this.extensionRegX = extensionRegX;
            this.iCodecClass = iCodecClass;
        }

        public ICodec getInstance() {
            try {
                return (ICodec) iCodecClass.getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException | RuntimeException e) {
                if (logger != null) {
                    logger.errorMessage("SoundSystemConfig", "Unable to instantiate codec " + iCodecClass.getName(), 0);
                }
                return null;
            }
        }
    }
}
