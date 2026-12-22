package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL10;
import top.outlands.harmonia.api.AudioException;

public final class OpenALErrorChecker {
    private OpenALErrorChecker() {
    }

    public static void checkAl(String operation) {
        int error = AL10.alGetError();
        if (error != AL10.AL_NO_ERROR) {
            throw new AudioException(operation + " failed: " + errorName(error));
        }
    }

    public static void checkAlc(long device, String operation) {
        int error = org.lwjgl.openal.ALC10.alcGetError(device);
        if (error != org.lwjgl.openal.ALC10.ALC_NO_ERROR) {
            throw new AudioException(operation + " failed: " + alcErrorName(error));
        }
    }

    private static String errorName(int error) {
        return switch (error) {
            case AL10.AL_INVALID_NAME -> "AL_INVALID_NAME";
            case AL10.AL_INVALID_ENUM -> "AL_INVALID_ENUM";
            case AL10.AL_INVALID_VALUE -> "AL_INVALID_VALUE";
            case AL10.AL_INVALID_OPERATION -> "AL_INVALID_OPERATION";
            case AL10.AL_OUT_OF_MEMORY -> "AL_OUT_OF_MEMORY";
            default -> "OpenAL error " + error;
        };
    }

    private static String alcErrorName(int error) {
        return switch (error) {
            case org.lwjgl.openal.ALC10.ALC_INVALID_DEVICE -> "ALC_INVALID_DEVICE";
            case org.lwjgl.openal.ALC10.ALC_INVALID_CONTEXT -> "ALC_INVALID_CONTEXT";
            case org.lwjgl.openal.ALC10.ALC_INVALID_ENUM -> "ALC_INVALID_ENUM";
            case org.lwjgl.openal.ALC10.ALC_INVALID_VALUE -> "ALC_INVALID_VALUE";
            case org.lwjgl.openal.ALC10.ALC_OUT_OF_MEMORY -> "ALC_OUT_OF_MEMORY";
            default -> "ALC error " + error;
        };
    }
}
