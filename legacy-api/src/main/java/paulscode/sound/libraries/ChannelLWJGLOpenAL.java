package paulscode.sound.libraries;

import paulscode.sound.Channel;

import javax.sound.sampled.AudioFormat;
import java.nio.IntBuffer;
import java.util.LinkedList;

/**
 * Compatibility façade for the original OpenAL channel. See {@link LibraryFacade}.
 */
public class ChannelLWJGLOpenAL extends Channel {
    public IntBuffer ALSource;
    public int ALformat;
    public int sampleRate;
    public float millisPreviouslyPlayed;

    public ChannelLWJGLOpenAL(int channelType, IntBuffer sourceData) {
        super(channelType);
        this.ALSource = sourceData;
    }

    @Override
    public void cleanup() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "cleanup");
    }

    public boolean attachBuffer(IntBuffer buffer) {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "attachBuffer");
    }

    @Override
    public void setAudioFormat(AudioFormat format) {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "setAudioFormat");
    }

    public void setFormat(int format, int sampleRate) {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "setFormat");
    }

    @Override
    public boolean preLoadBuffers(LinkedList<byte[]> buffers) {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "preLoadBuffers");
    }

    @Override
    public boolean queueBuffer(byte[] buffer) {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "queueBuffer");
    }

    @Override
    public int feedRawAudioData(byte[] data) {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "feedRawAudioData");
    }

    public float millisInBuffer(int buffer) {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "millisInBuffer");
    }

    @Override
    public float millisecondsPlayed() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "millisecondsPlayed");
    }

    @Override
    public int buffersProcessed() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "buffersProcessed");
    }

    @Override
    public void flush() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "flush");
    }

    @Override
    public void close() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "close");
    }

    @Override
    public void play() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "play");
    }

    @Override
    public void pause() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "pause");
    }

    @Override
    public void stop() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "stop");
    }

    @Override
    public void rewind() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "rewind");
    }

    @Override
    public boolean playing() {
        throw LibraryFacade.unsupported("ChannelLWJGLOpenAL", "playing");
    }
}
