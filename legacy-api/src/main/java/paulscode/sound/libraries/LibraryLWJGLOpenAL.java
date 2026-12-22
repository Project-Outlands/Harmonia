package paulscode.sound.libraries;

import paulscode.sound.Library;
import paulscode.sound.SoundSystemException;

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
