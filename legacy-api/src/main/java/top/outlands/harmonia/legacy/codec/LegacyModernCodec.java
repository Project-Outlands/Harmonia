package top.outlands.harmonia.legacy.codec;

import paulscode.sound.SoundBuffer;
import paulscode.sound.SoundSystemConfig;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.codec.DecoderRegistry;
import top.outlands.harmonia.legacy.LegacyFormats;
import top.outlands.harmonia.spi.codec.DecodedStream;

import javax.sound.sampled.AudioFormat;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

public abstract class LegacyModernCodec implements paulscode.sound.ICodec {
    private final String extension;
    private final DecoderRegistry decoderRegistry = new DecoderRegistry();
    private DecodedStream stream;
    private AudioFormat audioFormat;

    protected LegacyModernCodec(String extension) {
        this.extension = extension;
    }

    @Override
    public void reverseByteOrder(boolean reverse) {
    }

    @Override
    public boolean initialize(URL url) {
        cleanup();
        if (url == null) {
            return false;
        }
        try (InputStream input = url.openStream()) {
            stream = decoderRegistry.find(AudioResourceKey.of("legacy", "audio." + extension)).decode(input);
            audioFormat = LegacyFormats.toAudioFormat(stream.format());
            return true;
        } catch (Exception e) {
            cleanup();
            return false;
        }
    }

    @Override
    public boolean initialized() {
        return stream != null;
    }

    @Override
    public SoundBuffer read() {
        if (stream == null) {
            return null;
        }
        byte[] data = new byte[SoundSystemConfig.getStreamingBufferSize()];
        int read = stream.read(data, 0, data.length);
        if (read < 0) {
            return null;
        }
        byte[] trimmed = new byte[read];
        System.arraycopy(data, 0, trimmed, 0, read);
        return new SoundBuffer(trimmed, audioFormat);
    }

    @Override
    public SoundBuffer readAll() {
        if (stream == null) {
            return null;
        }
        var output = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = stream.read(chunk, 0, chunk.length)) != -1) {
            output.write(chunk, 0, read);
        }
        return new SoundBuffer(output.toByteArray(), audioFormat);
    }

    @Override
    public boolean endOfStream() {
        return stream == null;
    }

    @Override
    public void cleanup() {
        if (stream != null) {
            stream.close();
            stream = null;
        }
    }

    @Override
    public AudioFormat getAudioFormat() {
        return audioFormat;
    }
}
