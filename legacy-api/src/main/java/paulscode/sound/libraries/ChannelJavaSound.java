package paulscode.sound.libraries;

import paulscode.sound.Channel;
import paulscode.sound.SoundBuffer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.Clip;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.SourceDataLine;
import java.util.LinkedList;

/**
 * Compatibility façade for the original Java Sound channel. See {@link LibraryFacade}.
 */
public class ChannelJavaSound extends Channel {
    public Clip clip;
    public SourceDataLine sourceDataLine;

    public ChannelJavaSound(int channelType, Mixer mixer) {
        super(channelType);
    }

    @Override
    public void cleanup() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "cleanup");
    }

    public void newMixer(Mixer mixer) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "newMixer");
    }

    public boolean attachBuffer(SoundBuffer buffer) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "attachBuffer");
    }

    @Override
    public void setAudioFormat(AudioFormat format) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "setAudioFormat");
    }

    public boolean resetStream(AudioFormat format) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "resetStream");
    }

    public void setLooping(boolean toLoop) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "setLooping");
    }

    public void setPan(float pan) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "setPan");
    }

    public void setGain(float gain) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "setGain");
    }

    public void setPitch(float pitch) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "setPitch");
    }

    @Override
    public boolean preLoadBuffers(LinkedList<byte[]> buffers) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "preLoadBuffers");
    }

    @Override
    public boolean queueBuffer(byte[] buffer) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "queueBuffer");
    }

    @Override
    public boolean processBuffer() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "processBuffer");
    }

    @Override
    public int feedRawAudioData(byte[] data) {
        throw LibraryFacade.unsupported("ChannelJavaSound", "feedRawAudioData");
    }

    @Override
    public int buffersProcessed() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "buffersProcessed");
    }

    @Override
    public void flush() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "flush");
    }

    @Override
    public void close() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "close");
    }

    @Override
    public void play() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "play");
    }

    @Override
    public void pause() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "pause");
    }

    @Override
    public void stop() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "stop");
    }

    @Override
    public void rewind() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "rewind");
    }

    @Override
    public float millisecondsPlayed() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "millisecondsPlayed");
    }

    @Override
    public boolean playing() {
        throw LibraryFacade.unsupported("ChannelJavaSound", "playing");
    }
}
