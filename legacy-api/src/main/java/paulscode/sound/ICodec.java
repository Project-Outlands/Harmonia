package paulscode.sound;

import javax.sound.sampled.AudioFormat;
import java.net.URL;

public interface ICodec {
    void reverseByteOrder(boolean reverse);

    boolean initialize(URL url);

    boolean initialized();

    SoundBuffer read();

    SoundBuffer readAll();

    boolean endOfStream();

    void cleanup();

    AudioFormat getAudioFormat();
}
