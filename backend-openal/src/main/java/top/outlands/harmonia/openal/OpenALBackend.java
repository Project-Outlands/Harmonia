package top.outlands.harmonia.openal;

import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALC11;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.audio.AudioChannelId;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.ContextGeneration;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.spi.backend.*;

import java.nio.IntBuffer;
import java.util.Objects;

public final class OpenALBackend implements AudioBackend {
    public static final int DEFAULT_STREAM_BUFFER_SIZE = 65_536;
    public static final int DEFAULT_STREAM_BUFFER_COUNT = 4;

    private final OpenALStatistics statistics = new OpenALStatistics();
    private final OpenALListener listener = new OpenALListener();

    @Override
    public String name() {
        return "OpenAL";
    }

    public OpenALStatistics statistics() {
        return statistics;
    }

    OpenALListener listener() {
        return listener;
    }

    @Override
    public BackendDevice openDevice() throws Exception {
        OpenALNative.acquire();
        try {
            long pointer = ALC10.alcOpenDevice((java.nio.ByteBuffer) null);
            if (pointer == 0L) {
                OpenALErrorChecker.checkAlc(0L, "alcOpenDevice");
                throw new AudioException("alcOpenDevice returned null");
            }
            statistics.deviceOpened();
            return new OpenALDevice(pointer, this);
        } catch (RuntimeException | Error e) {
            OpenALNative.release();
            throw e;
        }
    }

    @Override
    public BackendContext createContext(BackendDevice device, ContextGeneration generation) throws Exception {
        var openAlDevice = requireDevice(device);
        long pointer = ALC10.alcCreateContext(openAlDevice.pointer(), (IntBuffer) null);
        if (pointer == 0L) {
            OpenALErrorChecker.checkAlc(openAlDevice.pointer(), "alcCreateContext");
            throw new AudioException("alcCreateContext returned null");
        }
        var context = new OpenALContext(pointer, openAlDevice, generation, this);
        try {
            context.makeCurrent(Thread.currentThread());
            var alcCapabilities = ALC.createCapabilities(openAlDevice.pointer());
            var alCapabilities = AL.createCapabilities(alcCapabilities);
            var backendCapabilities = new BackendCapabilities(
                    true,
                    AL10.alIsExtensionPresent("AL_EXT_EFX"),
                    true,
                    true,
                    0,
                    maxSources(openAlDevice)
            );
            context.initializeCapabilities(new OpenALContext.ALCapabilitiesHolder(
                    alCapabilities,
                    alcCapabilities.ALC_EXT_thread_local_context,
                    backendCapabilities
            ));
            // Bind the capabilities to this thread now that they exist, then switch OpenAL's own distance model off:
            // attenuation is computed per source (OpenALDistance) and applied through AL_GAIN, because the model is
            // context-wide and would be reset by every source that set it.
            context.makeCurrent(Thread.currentThread());
            AL10.alDistanceModel(AL10.AL_NONE);
            OpenALErrorChecker.checkAl("alDistanceModel");
            statistics.contextCreated();
            return context;
        } catch (RuntimeException | Error e) {
            context.close();
            throw e;
        }
    }

    @Override
    public BackendStreamingChannel createStreamingChannel(
            BackendContext context,
            PcmFormat format,
            PlaybackRequest request
    ) throws Exception {
        var openAlContext = requireContext(context);
        openAlContext.requireCurrent();
        int pointer = org.lwjgl.openal.AL10.alGenSources();
        OpenALErrorChecker.checkAl("alGenSources");
        var channel = new OpenALStreamingChannel(
                pointer,
                new AudioChannelId(pointer),
                format,
                DEFAULT_STREAM_BUFFER_SIZE,
                DEFAULT_STREAM_BUFFER_COUNT,
                listener
        );
        try {
            channel.setVolume(request.volume());
            channel.setPitch(request.pitch());
            channel.setPosition(request.position());
            channel.setVelocity(request.velocity());
            channel.setAttenuation(request.attenuation());
            channel.setRolloff(request.rolloff());
            channel.setLooping(request.looping());
            channel.setRelative(request.relativeToListener());
            statistics.channelCreated();
            return channel;
        } catch (RuntimeException | Error e) {
            channel.close();
            throw e;
        }
    }

    @Override
    public BackendBuffer createBuffer(BackendContext context, AudioBuffer buffer) throws Exception {
        var openAlContext = requireContext(context);
        openAlContext.requireCurrent();
        int pointer = org.lwjgl.openal.AL10.alGenBuffers();
        OpenALErrorChecker.checkAl("alGenBuffers");
        try {
            OpenALPcm.upload(pointer, buffer);
            statistics.bufferCreated(buffer.data().length);
            return new OpenALBuffer(pointer, buffer);
        } catch (RuntimeException | Error e) {
            org.lwjgl.openal.AL10.alDeleteBuffers(pointer);
            throw e;
        }
    }

    @Override
    public BackendChannel createChannel(BackendContext context, BackendBuffer buffer, PlaybackRequest request) throws Exception {
        var openAlContext = requireContext(context);
        openAlContext.requireCurrent();
        var openAlBuffer = requireBuffer(buffer);
        int pointer = org.lwjgl.openal.AL10.alGenSources();
        OpenALErrorChecker.checkAl("alGenSources");
        var channel = new OpenALChannel(pointer, new AudioChannelId(pointer), openAlBuffer.pointer(), listener);
        try {
            org.lwjgl.openal.AL10.alSourcei(pointer, org.lwjgl.openal.AL10.AL_BUFFER, openAlBuffer.pointer());
            OpenALErrorChecker.checkAl("alSourcei(AL_BUFFER)");
            channel.setVolume(request.volume());
            channel.setPitch(request.pitch());
            channel.setPosition(request.position());
            channel.setVelocity(request.velocity());
            channel.setAttenuation(request.attenuation());
            channel.setRolloff(request.rolloff());
            channel.setLooping(request.looping());
            channel.setRelative(request.relativeToListener());
            statistics.channelCreated();
            return channel;
        } catch (RuntimeException | Error e) {
            channel.close();
            throw e;
        }
    }

    void deviceClosed() {
        OpenALNative.release();
    }

    void contextClosed() {
        // Context statistics are cumulative for diagnostics.
    }

    private static OpenALBuffer requireBuffer(BackendBuffer buffer) {
        if (!(buffer instanceof OpenALBuffer openAlBuffer)) {
            throw new AudioException("Expected OpenALBuffer, got " + buffer);
        }
        return openAlBuffer;
    }

    private static OpenALDevice requireDevice(BackendDevice device) {
        if (!(device instanceof OpenALDevice openAlDevice)) {
            throw new AudioException("Expected OpenALDevice, got " + device);
        }
        return openAlDevice;
    }

    private static OpenALContext requireContext(BackendContext context) {
        if (!(context instanceof OpenALContext openAlContext)) {
            throw new AudioException("Expected OpenALContext, got " + context);
        }
        return openAlContext;
    }

    private static int maxSources(OpenALDevice device) {
        try {
            return ALC11.alcGetInteger(device.pointer(), ALC11.ALC_MONO_SOURCES)
                    + ALC11.alcGetInteger(device.pointer(), ALC11.ALC_STEREO_SOURCES);
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
