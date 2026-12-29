package top.outlands.harmonia.testkit;

import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.ContextGeneration;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.spi.backend.*;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public final class DummyAudioBackend implements AudioBackend {
    private final AtomicInteger devicesOpened = new AtomicInteger();
    private final AtomicInteger contextsCreated = new AtomicInteger();
    private final AtomicInteger buffersCreated = new AtomicInteger();
    private final AtomicInteger channelsCreated = new AtomicInteger();
    private final List<String> operations = new CopyOnWriteArrayList<>();
    private final List<DummyChannel> staticChannels = new CopyOnWriteArrayList<>();
    private volatile boolean failOpenDevice;

    public void failOpenDevice(boolean fail) {
        this.failOpenDevice = fail;
    }

    public List<String> operations() {
        return List.copyOf(operations);
    }

    public int devicesOpened() {
        return devicesOpened.get();
    }

    public int contextsCreated() {
        return contextsCreated.get();
    }

    public int buffersCreated() {
        return buffersCreated.get();
    }

    public int channelsCreated() {
        return channelsCreated.get();
    }

    public void finishStaticChannels() {
        staticChannels.forEach(DummyChannel::finish);
    }

    @Override
    public String name() {
        return "dummy";
    }

    @Override
    public BackendDevice openDevice() throws Exception {
        operations.add("openDevice");
        if (failOpenDevice) {
            throw new IllegalStateException("simulated device failure");
        }
        devicesOpened.incrementAndGet();
        return new DummyDevice(operations);
    }

    @Override
    public BackendContext createContext(BackendDevice device, ContextGeneration generation) {
        operations.add("createContext:" + generation.value());
        contextsCreated.incrementAndGet();
        return new DummyContext(generation, operations);
    }

    @Override
    public BackendBuffer createBuffer(BackendContext context, AudioBuffer buffer) {
        operations.add("createBuffer:" + buffer.id().value());
        buffersCreated.incrementAndGet();
        return new DummyBuffer(buffer, operations);
    }

    @Override
    public BackendChannel createChannel(BackendContext context, BackendBuffer buffer, PlaybackRequest request) {
        operations.add("createChannel");
        channelsCreated.incrementAndGet();
        var channel = new DummyChannel(new AudioChannelId(channelsCreated.get()), request, operations);
        staticChannels.add(channel);
        return channel;
    }

    @Override
    public BackendStreamingChannel createStreamingChannel(
            BackendContext context,
            PcmFormat format,
            PlaybackRequest request
    ) {
        operations.add("createStreamingChannel");
        channelsCreated.incrementAndGet();
        return new DummyStreamingChannel(
                new AudioChannelId(channelsCreated.get()),
                format,
                65_536,
                4,
                operations
        );
    }

    private record DummyDevice(List<String> operations) implements BackendDevice {
        @Override
        public String name() {
            return "dummy-device";
        }

        @Override
        public void close() {
            operations.add("closeDevice");
        }
    }

    private static final class DummyContext implements BackendContext {
        private final ContextGeneration generation;
        private final List<String> operations;
        private volatile Thread currentThread;
        private volatile boolean closed;

        private DummyContext(ContextGeneration generation, List<String> operations) {
            this.generation = generation;
            this.operations = operations;
        }

        @Override
        public ContextGeneration generation() {
            return generation;
        }

        @Override
        public void makeCurrent(Thread thread) {
            currentThread = thread;
            operations.add("makeCurrent:" + generation.value());
        }

        @Override
        public boolean isCurrent() {
            return currentThread == Thread.currentThread() && !closed;
        }

        @Override
        public void setListenerPosition(float x, float y, float z) {
            operations.add("listenerPosition:" + x + ":" + y + ":" + z);
        }

        @Override
        public void setListenerOrientation(float x, float y, float z, float upX, float upY, float upZ) {
            operations.add("listenerOrientation:" + x + ":" + y + ":" + z);
        }

        @Override
        public void setListenerVelocity(float x, float y, float z) {
            operations.add("listenerVelocity:" + x + ":" + y + ":" + z);
        }

        @Override
        public void close() {
            closed = true;
            operations.add("closeContext:" + generation.value());
        }
    }

    private record DummyBuffer(AudioBuffer audioData, List<String> operations) implements BackendBuffer {
        @Override
        public AudioBufferId id() {
            return audioData.id();
        }

        @Override
        public void close() {
            operations.add("closeBuffer:" + id().value());
        }
    }

    private static final class DummyChannel implements BackendChannel {
        private final AudioChannelId id;
        private final List<String> operations;
        private volatile boolean playing;
        private volatile boolean looping;
        private volatile float volume = 1.0F;
        private volatile float pitch = 1.0F;
        private volatile AudioPosition position = AudioPosition.ZERO;
        private volatile AudioVelocity velocity = AudioVelocity.ZERO;
        private volatile AttenuationModel attenuation = AttenuationModel.NONE;
        private volatile RolloffModel rolloff = RolloffModel.DEFAULT;
        private volatile boolean relative;

        private DummyChannel(AudioChannelId id, PlaybackRequest request, List<String> operations) {
            this.id = id;
            this.operations = operations;
            this.looping = request.looping();
            this.volume = request.volume();
            this.pitch = request.pitch();
            this.position = request.position();
            this.velocity = request.velocity();
            this.attenuation = request.attenuation();
            this.rolloff = request.rolloff();
            this.relative = request.relativeToListener();
        }

        @Override
        public AudioChannelId id() {
            return id;
        }

        @Override
        public void play() {
            playing = true;
            operations.add("play:" + id.value());
        }

        @Override
        public void pause() {
            playing = false;
            operations.add("pause:" + id.value());
        }

        @Override
        public void stop() {
            playing = false;
            operations.add("stop:" + id.value());
        }

        public void finish() {
            playing = false;
        }

        @Override
        public void rewind() {
            operations.add("rewind:" + id.value());
        }

        @Override
        public boolean playing() {
            return playing;
        }

        @Override
        public void setVolume(float volume) {
            this.volume = volume;
            operations.add("volume:" + id.value() + ":" + volume);
        }

        @Override
        public void setPitch(float pitch) {
            this.pitch = pitch;
            operations.add("pitch:" + id.value() + ":" + pitch);
        }

        @Override
        public void setPosition(AudioPosition position) {
            this.position = position;
            operations.add("position:" + id.value());
        }

        @Override
        public void setVelocity(AudioVelocity velocity) {
            this.velocity = velocity;
            operations.add("velocity:" + id.value());
        }

        @Override
        public void setAttenuation(AttenuationModel attenuation) {
            this.attenuation = attenuation;
            operations.add("attenuation:" + id.value());
        }

        @Override
        public void setRolloff(RolloffModel rolloff) {
            this.rolloff = rolloff;
            operations.add("rolloff:" + id.value());
        }

        @Override
        public void setLooping(boolean looping) {
            this.looping = looping;
            operations.add("looping:" + id.value() + ":" + looping);
        }

        @Override
        public void setRelative(boolean relative) {
            this.relative = relative;
            operations.add("relative:" + id.value() + ":" + relative);
        }

        @Override
        public void close() {
            playing = false;
            operations.add("closeChannel:" + id.value());
        }
    }
}
