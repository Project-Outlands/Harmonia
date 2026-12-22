package top.outlands.harmonia.legacy;

public final class LegacyBridges {
    private static volatile LegacyAudioBridge installed;

    private LegacyBridges() {
    }

    public static void install(LegacyAudioBridge bridge) {
        installed = bridge;
    }

    public static LegacyAudioBridge getInstalled() {
        return installed;
    }

    public static void clear() {
        installed = null;
    }
}
