package paulscode.sound.libraries;

import paulscode.sound.Channel;
import paulscode.sound.FilenameURL;
import paulscode.sound.SoundBuffer;
import paulscode.sound.Source;

import javax.sound.sampled.AudioFormat;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * Compatibility façade for the original OpenAL source. See {@link LibraryFacade}.
 */
public class SourceLWJGLOpenAL extends Source {
    public SourceLWJGLOpenAL(FloatBuffer listenerData, IntBuffer sourceData, boolean priority,
                             boolean toStream, boolean toLoop, String sourcename,
                             FilenameURL filenameURL, SoundBuffer soundBuffer, float x, float y,
                             float z, int attModel, float distOrRoll, boolean temporary) {
        super(priority, toStream, toLoop, sourcename, filenameURL, soundBuffer, x, y, z,
                attModel, distOrRoll, temporary);
    }

    public SourceLWJGLOpenAL(FloatBuffer listenerData, IntBuffer sourceData, Source source,
                             SoundBuffer soundBuffer) {
        super(source, soundBuffer);
    }

    public SourceLWJGLOpenAL(FloatBuffer listenerData, AudioFormat rawDataFormat, boolean priority,
                             String sourcename, float x, float y, float z, int attModel,
                             float distOrRoll) {
        super(rawDataFormat, priority, sourcename, x, y, z, attModel, distOrRoll);
    }

    @Override
    public void cleanup() {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "cleanup");
    }

    public void changeSource(FloatBuffer listenerData, IntBuffer sourceData, boolean priority,
                             boolean toStream, boolean toLoop, String sourcename,
                             FilenameURL filenameURL, SoundBuffer soundBuffer, float x, float y,
                             float z, int attModel, float distOrRoll, boolean temporary) {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "changeSource");
    }

    @Override
    public boolean incrementSoundSequence() {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "incrementSoundSequence");
    }

    @Override
    public void listenerMoved() {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "listenerMoved");
    }

    @Override
    public void setPosition(float x, float y, float z) {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "setPosition");
    }

    @Override
    public void positionChanged() {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "positionChanged");
    }

    @Override
    public void setLooping(boolean looping) {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "setLooping");
    }

    @Override
    public void setAttenuation(int attModel) {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "setAttenuation");
    }

    @Override
    public void setDistOrRoll(float distOrRoll) {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "setDistOrRoll");
    }

    @Override
    public void setVelocity(float x, float y, float z) {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "setVelocity");
    }

    @Override
    public void setPitch(float pitch) {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "setPitch");
    }

    @Override
    public void play(Channel channel) {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "play");
    }

    @Override
    public boolean preLoad() {
        throw LibraryFacade.unsupported("SourceLWJGLOpenAL", "preLoad");
    }
}
