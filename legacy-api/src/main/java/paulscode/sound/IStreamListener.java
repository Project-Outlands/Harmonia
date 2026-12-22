package paulscode.sound;

public interface IStreamListener {
    void endOfStream(String sourcename, int queueSize);
}
