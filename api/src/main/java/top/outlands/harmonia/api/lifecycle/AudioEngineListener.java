package top.outlands.harmonia.api.lifecycle;

@FunctionalInterface
public interface AudioEngineListener {
    void onEvent(AudioEngineEvent event);
}
