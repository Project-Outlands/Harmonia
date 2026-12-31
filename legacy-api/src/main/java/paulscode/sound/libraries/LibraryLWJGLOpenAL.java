package paulscode.sound.libraries;

import paulscode.sound.Channel;
import paulscode.sound.FilenameURL;
import paulscode.sound.Library;
import paulscode.sound.ListenerData;
import paulscode.sound.SoundBuffer;
import paulscode.sound.SoundSystemException;
import paulscode.sound.Source;

import javax.sound.sampled.AudioFormat;
import java.util.HashMap;

/**
 * Compatibility façade for the original OpenAL library. See {@link LibraryFacade}.
 *
 * <p>Only the metadata is real: {@code SoundSystemConfig.addLibrary(LibraryLWJGLOpenAL.class)} and
 * {@code new SoundSystem(LibraryLWJGLOpenAL.class)} register the class, they never instantiate it. Harmonia's
 * {@code SoundSystem} drives its own {@link Library}, so nothing here has an OpenAL library behind it.
 */
public class LibraryLWJGLOpenAL extends Library {
    public LibraryLWJGLOpenAL() throws SoundSystemException {
        super();
    }

    public static boolean libraryCompatible() {
        return true;
    }

    public static boolean alPitchSupported() {
        return true;
    }

    public static String getTitle() {
        return "LWJGL OpenAL";
    }

    public static String getDescription() {
        return "Compatibility façade backed by Harmonia OpenAL";
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public void init() throws SoundSystemException {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "init");
    }

    @Override
    protected Channel createChannel(int type) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "createChannel");
    }

    @Override
    public void cleanup() {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "cleanup");
    }

    @Override
    public boolean loadSound(FilenameURL filename) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "loadSound");
    }

    @Override
    public boolean loadSound(SoundBuffer buffer, String filename) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "loadSound");
    }

    @Override
    public void unloadSound(String filename) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "unloadSound");
    }

    @Override
    public void setMasterVolume(float volume) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "setMasterVolume");
    }

    @Override
    public void newSource(boolean priority, boolean toStream, boolean toLoop, String sourcename,
                          FilenameURL filenameURL, float x, float y, float z, int attModel,
                          float distOrRoll) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "newSource");
    }

    @Override
    public void rawDataStream(AudioFormat format, boolean priority, String sourcename,
                              float x, float y, float z, int attModel, float distOrRoll) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "rawDataStream");
    }

    @Override
    public void quickPlay(boolean priority, boolean toStream, boolean toLoop, String sourcename,
                          FilenameURL filenameURL, float x, float y, float z, int attModel,
                          float distOrRoll, boolean temporary) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "quickPlay");
    }

    @Override
    public void copySources(HashMap<String, Source> sources) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "copySources");
    }

    @Override
    public void setListenerPosition(float x, float y, float z) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "setListenerPosition");
    }

    @Override
    public void setListenerAngle(float angle) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "setListenerAngle");
    }

    @Override
    public void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "setListenerOrientation");
    }

    @Override
    public void setListenerData(ListenerData listener) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "setListenerData");
    }

    @Override
    public void setListenerVelocity(float x, float y, float z) {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "setListenerVelocity");
    }

    @Override
    public void dopplerChanged() {
        throw LibraryFacade.unsupported("LibraryLWJGLOpenAL", "dopplerChanged");
    }

    public static class Exception extends SoundSystemException {
        public static final int NO_AL_PITCH = 1;
        public static final int CREATE = 2;
        public static final int OUT_OF_MEMORY = 3;
        public static final int INVALID_VALUE = 4;
        public static final int INVALID_OPERATION = 5;
        public static final int LISTENER = 6;
        public static final int INVALID_NAME = 7;
        public static final int INVALID_ENUM = 8;

        public Exception(String message) {
            super(message);
        }

        public Exception(String message, int type) {
            super(message, type);
        }
    }
}
