package paulscode.sound;

import javax.sound.sampled.AudioFormat;
import java.util.LinkedList;

public class Channel {
    protected Class libraryType;
    public int channelType;
    public Source attachedSource;
    public int buffersUnqueued;

    public Channel(int channelType) {
        this.channelType = channelType;
        libraryType = getClass();
    }

    public void cleanup() {
        attachedSource = null;
    }

    public boolean preLoadBuffers(LinkedList<byte[]> buffers) {
        return true;
    }

    public boolean queueBuffer(byte[] buffer) {
        return attachedSource != null && attachedSource.feedRawAudioData(this, buffer) >= 0;
    }

    public int feedRawAudioData(byte[] data) {
        return attachedSource == null ? -1 : attachedSource.feedRawAudioData(this, data);
    }

    public int buffersProcessed() {
        return 0;
    }

    public float millisecondsPlayed() {
        return attachedSource == null ? 0.0F : attachedSource.millisecondsPlayed();
    }

    public boolean processBuffer() {
        return false;
    }

    public void setAudioFormat(AudioFormat format) {
    }

    public void flush() {
        if (attachedSource != null) {
            attachedSource.flush();
        }
    }

    public void close() {
        cleanup();
    }

    public void play() {
        if (attachedSource != null) {
            attachedSource.play(this);
        }
    }

    public void pause() {
        if (attachedSource != null) {
            attachedSource.pause();
        }
    }

    public void stop() {
        if (attachedSource != null) {
            attachedSource.stop();
        }
    }

    public void rewind() {
        if (attachedSource != null) {
            attachedSource.rewind();
        }
    }

    public boolean playing() {
        return attachedSource != null && attachedSource.playing();
    }

    public String getClassName() {
        return getClass().getName();
    }

    protected void message(String message) {
    }

    protected void importantMessage(String message) {
    }

    protected boolean errorCheck(boolean error, String message) {
        return error;
    }

    protected void errorMessage(String message) {
    }

    protected void printStackTrace(Exception exception) {
    }
}
