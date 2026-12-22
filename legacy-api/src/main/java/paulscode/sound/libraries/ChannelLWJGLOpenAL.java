package paulscode.sound.libraries;

import paulscode.sound.Channel;

import java.nio.IntBuffer;

public class ChannelLWJGLOpenAL extends Channel {
    public IntBuffer ALSource;
    public int ALformat;
    public int sampleRate;
    public float millisPreviouslyPlayed;

    public ChannelLWJGLOpenAL(int channelType, IntBuffer sourceData) {
        super(channelType);
        this.ALSource = sourceData;
    }

    public boolean attachBuffer(IntBuffer buffer) {
        return true;
    }

    public void setFormat(int format, int sampleRate) {
        this.ALformat = format;
        this.sampleRate = sampleRate;
    }

    public float millisInBuffer(int buffer) {
        return 0.0F;
    }
}
