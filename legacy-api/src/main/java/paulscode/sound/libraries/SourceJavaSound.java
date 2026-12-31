package paulscode.sound.libraries;

import paulscode.sound.Channel;
import paulscode.sound.FilenameURL;
import paulscode.sound.ListenerData;
import paulscode.sound.SoundBuffer;
import paulscode.sound.Source;

import javax.sound.sampled.AudioFormat;

/**
 * Compatibility façade for the original Java Sound source. See {@link LibraryFacade}.
 */
public class SourceJavaSound extends Source {
    protected ChannelJavaSound channelJavaSound;
    public ListenerData listener;

    public SourceJavaSound(ListenerData listener, boolean priority, boolean toStream,
                           boolean toLoop, String sourcename, FilenameURL filenameURL,
                           SoundBuffer soundBuffer, float x, float y, float z, int attModel,
                           float distOrRoll, boolean temporary) {
        super(priority, toStream, toLoop, sourcename, filenameURL, soundBuffer, x, y, z,
                attModel, distOrRoll, temporary);
    }

    public SourceJavaSound(ListenerData listener, Source source, SoundBuffer soundBuffer) {
        super(source, soundBuffer);
    }

    public SourceJavaSound(ListenerData listener, AudioFormat rawDataFormat, boolean priority,
                           String sourcename, float x, float y, float z, int attModel,
                           float distOrRoll) {
        super(rawDataFormat, priority, sourcename, x, y, z, attModel, distOrRoll);
    }

    @Override
    public void cleanup() {
        throw LibraryFacade.unsupported("SourceJavaSound", "cleanup");
    }

    public void changeSource(boolean priority, boolean toStream, boolean toLoop,
                             String sourcename, FilenameURL filenameURL, SoundBuffer soundBuffer,
                             float x, float y, float z, int attModel, float distOrRoll,
                             boolean temporary) {
        throw LibraryFacade.unsupported("SourceJavaSound", "changeSource");
    }

    @Override
    public void listenerMoved() {
        throw LibraryFacade.unsupported("SourceJavaSound", "listenerMoved");
    }

    @Override
    public void setVelocity(float x, float y, float z) {
        throw LibraryFacade.unsupported("SourceJavaSound", "setVelocity");
    }

    @Override
    public void setPosition(float x, float y, float z) {
        throw LibraryFacade.unsupported("SourceJavaSound", "setPosition");
    }

    @Override
    public void positionChanged() {
        throw LibraryFacade.unsupported("SourceJavaSound", "positionChanged");
    }

    @Override
    public void setPitch(float pitch) {
        throw LibraryFacade.unsupported("SourceJavaSound", "setPitch");
    }

    @Override
    public void setAttenuation(int attModel) {
        throw LibraryFacade.unsupported("SourceJavaSound", "setAttenuation");
    }

    @Override
    public void setDistOrRoll(float distOrRoll) {
        throw LibraryFacade.unsupported("SourceJavaSound", "setDistOrRoll");
    }

    @Override
    public void play(Channel channel) {
        throw LibraryFacade.unsupported("SourceJavaSound", "play");
    }

    @Override
    public boolean preLoad() {
        throw LibraryFacade.unsupported("SourceJavaSound", "preLoad");
    }

    public void calculateGain() {
        throw LibraryFacade.unsupported("SourceJavaSound", "calculateGain");
    }

    public void calculatePan() {
        throw LibraryFacade.unsupported("SourceJavaSound", "calculatePan");
    }

    public void calculatePitch() {
        throw LibraryFacade.unsupported("SourceJavaSound", "calculatePitch");
    }

    public float min(float a, float b) {
        throw LibraryFacade.unsupported("SourceJavaSound", "min");
    }
}
