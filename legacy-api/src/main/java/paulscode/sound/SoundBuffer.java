package paulscode.sound;

import javax.sound.sampled.AudioFormat;

import java.util.Arrays;

public class SoundBuffer {
    public byte[] audioData;
    public AudioFormat audioFormat;

    public SoundBuffer(byte[] audioData, AudioFormat audioFormat) {
        this.audioData = audioData;
        this.audioFormat = audioFormat;
    }

    public void cleanup() {
        audioData = null;
        audioFormat = null;
    }

    public void trimData(int maxLength) {
        if (audioData == null || maxLength == 0) {
            audioData = null;
        } else if (audioData.length > maxLength) {
            audioData = Arrays.copyOf(audioData, Math.max(0, maxLength));
        }
    }
}
