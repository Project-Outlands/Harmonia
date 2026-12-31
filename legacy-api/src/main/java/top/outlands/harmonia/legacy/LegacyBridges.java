package top.outlands.harmonia.legacy;

public final class LegacyBridges {
    private static final Object LOCK = new Object();
    private static volatile LegacyAudioBridge installed;

    private LegacyBridges() {
    }

    public static void install(LegacyAudioBridge bridge) {
        synchronized (LOCK) {
            installed = bridge;
        }
    }

    public static LegacyAudioBridge getInstalled() {
        return installed;
    }

    public static void clear() {
        synchronized (LOCK) {
            installed = null;
        }
    }

    /**
     * Clears the installed bridge, but only when it is still {@code bridge}.
     *
     * <p>Whoever installed a bridge cleans up after itself, and by then another thread may have installed a
     * different one. Reading the field and clearing it has to be one step, or the bridge that just replaced it
     * would be dropped as well and the next SoundSystem would be built on an engine nobody installed.
     *
     * @return whether the installed bridge was {@code bridge} and has been cleared
     */
    public static boolean clearIfInstalled(LegacyAudioBridge bridge) {
        synchronized (LOCK) {
            if (installed != bridge) {
                return false;
            }
            installed = null;
            return true;
        }
    }
}
