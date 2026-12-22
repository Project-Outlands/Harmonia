package paulscode.sound;

import javax.sound.midi.MetaMessage;
import java.net.URL;

public class MidiChannel implements javax.sound.midi.MetaEventListener {
    protected float fadeOutGain;
    protected float fadeInGain;
    protected long fadeOutMilis;
    protected long fadeInMilis;
    protected long lastFadeCheck;
    private String sourcename;
    private FilenameURL filenameURL;
    private boolean looping;
    private float volume = 1.0F;

    public MidiChannel(boolean priority, String sourcename, String filename) {
        this(priority, sourcename, new FilenameURL(filename));
    }

    public MidiChannel(boolean priority, String sourcename, URL url, String filename) {
        this(priority, sourcename, new FilenameURL(url, filename));
    }

    public MidiChannel(boolean priority, String sourcename, FilenameURL filenameURL) {
        this.sourcename = sourcename;
        this.filenameURL = filenameURL;
    }

    public void cleanup() {
        filenameURL = null;
    }

    public void queueSound(FilenameURL filenameURL) {
        this.filenameURL = filenameURL;
    }

    public void dequeueSound(String filename) {
    }

    public void fadeOut(FilenameURL filenameURL, long millis) {
    }

    public void fadeOutIn(FilenameURL filenameURL, long out, long in) {
    }

    public void play() {
    }

    public void stop() {
    }

    public void pause() {
    }

    public void rewind() {
    }

    public void setVolume(float volume) {
        this.volume = volume;
    }

    public float getVolume() {
        return volume;
    }

    public void switchSource(boolean priority, String sourcename, String filename) {
        switchSource(priority, sourcename, new FilenameURL(filename));
    }

    public void switchSource(boolean priority, String sourcename, URL url, String filename) {
        switchSource(priority, sourcename, new FilenameURL(url, filename));
    }

    public void switchSource(boolean priority, String sourcename, FilenameURL filenameURL) {
        this.sourcename = sourcename;
        this.filenameURL = filenameURL;
    }

    public void setLooping(boolean looping) {
        this.looping = looping;
    }

    public boolean getLooping() {
        return looping;
    }

    public boolean loading() {
        return false;
    }

    public void setSourcename(String sourcename) {
        this.sourcename = sourcename;
    }

    public String getSourcename() {
        return sourcename;
    }

    public void setFilenameURL(FilenameURL filenameURL) {
        this.filenameURL = filenameURL;
    }

    public String getFilename() {
        return filenameURL == null ? null : filenameURL.getFilename();
    }

    public FilenameURL getFilenameURL() {
        return filenameURL;
    }

    @Override
    public void meta(MetaMessage message) {
    }

    public void resetGain() {
        volume = 1.0F;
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
