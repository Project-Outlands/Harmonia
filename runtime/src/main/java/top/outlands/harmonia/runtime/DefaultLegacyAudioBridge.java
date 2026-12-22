package top.outlands.harmonia.runtime;

import paulscode.sound.FilenameURL;
import paulscode.sound.ICodec;
import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.stream.PcmStream;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.codec.DecoderRegistry;
import top.outlands.harmonia.legacy.LegacyAudioBridge;
import top.outlands.harmonia.legacy.LegacyByteArrayPcmStream;
import top.outlands.harmonia.legacy.LegacyPlaybackOptions;
import top.outlands.harmonia.legacy.codec.LegacyCodecAdapter;
import top.outlands.harmonia.legacy.codec.LegacyCodecRegistry;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.concurrent.atomic.AtomicLong;

public final class DefaultLegacyAudioBridge implements LegacyAudioBridge {
    private final AudioEngine engine;
    private final DecoderRegistry decoderRegistry;
    private final AtomicLong bufferIds = new AtomicLong();
    private volatile float masterVolume = 1.0F;
    private volatile float listenerX;
    private volatile float listenerY;
    private volatile float listenerZ;
    private volatile float lookX;
    private volatile float lookY;
    private volatile float lookZ = -1.0F;
    private volatile float upX;
    private volatile float upY = 1.0F;
    private volatile float upZ = -1.0F;
    private volatile float velocityX;
    private volatile float velocityY;
    private volatile float velocityZ;
    private volatile float dopplerFactor = 1.0F;
    private volatile float dopplerVelocity = 1.0F;

    public DefaultLegacyAudioBridge(AudioEngine engine) {
        this.engine = engine;
        this.decoderRegistry = new DecoderRegistry();
    }

    @Override
    public void initialize() {
        engine.initialize();
    }

    @Override
    public boolean isInitialized() {
        return engine.state() == top.outlands.harmonia.api.AudioEngineState.RUNNING;
    }

    @Override
    public AudioEngine engine() {
        return engine;
    }

    @Override
    public AudioSource engineSource(PlaybackHandle handle) {
        return engine.source(handle);
    }

    @Override
    public AudioBuffer loadStatic(FilenameURL filename) throws Exception {
        URL url = requireUrl(filename);
        ICodec legacyCodec = LegacyCodecRegistry.find(filename.getFilename());
        if (legacyCodec != null) {
            try (DecodedStream stream = LegacyCodecAdapter.open(legacyCodec, url)) {
                return readAll(stream);
            }
        }
        try (InputStream input = url.openStream();
             DecodedStream stream = decoderRegistry.find(resourceKey(filename)).decode(input)) {
            return readAll(stream);
        }
    }

    @Override
    public PcmStream openStreaming(FilenameURL filename) throws Exception {
        URL url = requireUrl(filename);
        ICodec legacyCodec = LegacyCodecRegistry.find(filename.getFilename());
        if (legacyCodec != null) {
            return LegacyCodecAdapter.open(legacyCodec, url);
        }
        InputStream input = url.openStream();
        try {
            return decoderRegistry.find(resourceKey(filename)).decode(input);
        } catch (RuntimeException | Error e) {
            input.close();
            throw e;
        }
    }

    @Override
    public PlaybackHandle playStatic(AudioBuffer buffer, LegacyPlaybackOptions options) {
        PcmStream stream = new LegacyByteArrayPcmStream(buffer.data(), buffer.format());
        PlaybackRequest request = request(null, stream, false, options);
        return engine.play(request);
    }

    @Override
    public PlaybackHandle playStreaming(PcmStream stream, LegacyPlaybackOptions options) {
        return engine.play(request(null, stream, true, options));
    }

    @Override
    public PlaybackHandle openRawStream(top.outlands.harmonia.api.format.PcmFormat format,
                                        LegacyPlaybackOptions options) {
        PlaybackHandle handle = engine.openRawStream(format, options.streamingPolicy());
        AudioSource source = engine.source(handle);
        source.setVolume(scaledVolume(options.volume()));
        source.setPitch(options.pitch());
        source.setPosition(new AudioPosition(options.x(), options.y(), options.z()));
        source.setVelocity(AudioVelocity.ZERO);
        source.setAttenuation(attenuation(options.attenuation()));
        source.setRolloff(new RolloffModel(options.distOrRoll()));
        source.setLooping(options.looping());
        return handle;
    }

    @Override
    public void stop(PlaybackHandle handle) {
        engine.stop(handle);
    }

    @Override
    public void pause(PlaybackHandle handle) {
        engine.pause(handle);
    }

    @Override
    public void resume(PlaybackHandle handle) {
        engine.resume(handle);
    }

    @Override
    public void setVolume(PlaybackHandle handle, float volume) {
        engine.source(handle).setVolume(scaledVolume(volume));
    }

    @Override
    public float getVolume(PlaybackHandle handle) {
        float volume = engine.source(handle).volume();
        return volume;
    }

    @Override
    public void setPitch(PlaybackHandle handle, float pitch) {
        engine.source(handle).setPitch(pitch);
    }

    @Override
    public float getPitch(PlaybackHandle handle) {
        return engine.source(handle).pitch();
    }

    @Override
    public void setPosition(PlaybackHandle handle, float x, float y, float z) {
        engine.source(handle).setPosition(new AudioPosition(x, y, z));
    }

    @Override
    public void setVelocity(PlaybackHandle handle, float x, float y, float z) {
        engine.source(handle).setVelocity(new AudioVelocity(x, y, z));
    }

    @Override
    public void setAttenuation(PlaybackHandle handle, int model) {
        engine.source(handle).setAttenuation(attenuation(model));
    }

    @Override
    public void setDistOrRoll(PlaybackHandle handle, float value) {
        engine.source(handle).setRolloff(new RolloffModel(value));
    }

    @Override
    public void setLooping(PlaybackHandle handle, boolean looping) {
        engine.source(handle).setLooping(looping);
    }

    @Override
    public void feedRawAudioData(PlaybackHandle handle, byte[] data) {
        engine.feedRawAudioData(handle, data);
    }

    @Override
    public void finishRawInput(PlaybackHandle handle) {
        engine.finishRawInput(handle);
    }

    @Override
    public void setMasterVolume(float volume) {
        masterVolume = Math.max(0.0F, volume);
        engine.setMasterVolume(masterVolume);
    }

    @Override
    public float getMasterVolume() {
        return engine.getMasterVolume();
    }

    @Override
    public void setListenerPosition(float x, float y, float z) {
        listenerX = x;
        listenerY = y;
        listenerZ = z;
        engine.setListenerPosition(x, y, z);
    }

    @Override
    public void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ) {
        lookX = x;
        lookY = y;
        lookZ = z;
        this.upX = upX;
        this.upY = upY;
        this.upZ = upZ;
        engine.setListenerOrientation(x, y, z, upX, upY, upZ);
    }

    @Override
    public void setListenerVelocity(float x, float y, float z) {
        velocityX = x;
        velocityY = y;
        velocityZ = z;
        engine.setListenerVelocity(x, y, z);
    }

    @Override
    public void changeDopplerFactor(float factor) {
        dopplerFactor = factor;
    }

    @Override
    public void changeDopplerVelocity(float velocity) {
        dopplerVelocity = velocity;
    }

    @Override
    public void update() {
        engine.update(System.nanoTime());
    }

    @Override
    public void close() {
        engine.close();
    }

    private PlaybackRequest request(AudioResourceKey resourceKey, PcmStream stream,
                                    boolean streaming, LegacyPlaybackOptions options) {
        return new PlaybackRequest(
                resourceKey,
                stream,
                streaming,
                options.looping(),
                scaledVolume(options.volume()),
                options.pitch(),
                new AudioPosition(options.x(), options.y(), options.z()),
                AudioVelocity.ZERO,
                attenuation(options.attenuation()),
                new RolloffModel(options.distOrRoll()),
                0.0F,
                "master",
                options.relative(),
                options.streamingPolicy()
        );
    }

    private float scaledVolume(float volume) {
        return volume;
    }

    private static AttenuationModel attenuation(int model) {
        return switch (model) {
            case 0 -> AttenuationModel.NONE;
            case 2 -> AttenuationModel.LINEAR;
            default -> AttenuationModel.INVERSE;
        };
    }

    private AudioBuffer readAll(DecodedStream stream) throws IOException {
        var output = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = stream.read(chunk, 0, chunk.length)) != -1) {
            output.write(chunk, 0, read);
        }
        return new AudioBuffer(
                new AudioBufferId(bufferIds.incrementAndGet()),
                stream.format(),
                output.toByteArray()
        );
    }

    private static URL requireUrl(FilenameURL filename) throws IOException {
        if (filename == null || filename.getURL() == null) {
            throw new IOException("Unable to resolve filename URL");
        }
        return filename.getURL();
    }

    private static AudioResourceKey resourceKey(FilenameURL filename) {
        String path = filename == null ? "audio.ogg" : filename.getFilename();
        if (path == null || path.isBlank()) {
            path = "audio.ogg";
        }
        return AudioResourceKey.of("legacy", path);
    }
}
