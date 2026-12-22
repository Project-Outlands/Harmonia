package top.outlands.harmonia.legacy;

@FunctionalInterface
public interface LegacyBridgeProvider {
    LegacyAudioBridge create();
}
