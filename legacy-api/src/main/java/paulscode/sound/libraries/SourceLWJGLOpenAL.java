package paulscode.sound.libraries;

import paulscode.sound.FilenameURL;
import paulscode.sound.SoundBuffer;
import paulscode.sound.Source;

import javax.sound.sampled.AudioFormat;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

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

    public void changeSource(FloatBuffer listenerData, IntBuffer sourceData, boolean priority,
                             boolean toStream, boolean toLoop, String sourcename,
                             FilenameURL filenameURL, SoundBuffer soundBuffer, float x, float y,
                             float z, int attModel, float distOrRoll, boolean temporary) {
        super.changeSource(priority, toStream, toLoop, sourcename, filenameURL, soundBuffer,
                x, y, z, attModel, distOrRoll, temporary);
    }
}
