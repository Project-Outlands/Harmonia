package top.outlands.harmonia.api.audio;

@FunctionalInterface
public interface AudioTask<T> {
    T run() throws Exception;
}
