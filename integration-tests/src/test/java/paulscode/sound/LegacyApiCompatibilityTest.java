package paulscode.sound;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import top.outlands.harmonia.api.AudioEngineState;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.legacy.LegacyPlaybackOptions;
import top.outlands.harmonia.runtime.DefaultLegacyAudioBridge;
import top.outlands.harmonia.runtime.DefaultLegacyBridgeProvider;
import top.outlands.harmonia.legacy.LegacyBridges;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.DummyAudioBackend;

import javax.sound.sampled.AudioFormat;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LegacyApiCompatibilityTest {
    @TempDir
    Path tempDir;

    @Test
    void preservesConfigCommandAndPublicFieldBehaviour() throws Exception {
        SoundSystemConfig.setNumberNormalChannels(32);
        assertEquals(32, SoundSystemConfig.getNumberNormalChannels());

        CommandObject command = new CommandObject(
                CommandObject.NEW_SOURCE,
                true,
                false,
                false,
                "source",
                new FilenameURL("source.wav"),
                1.0F,
                2.0F,
                3.0F,
                SoundSystemConfig.ATTENUATION_ROLLOFF,
                0.03F
        );
        assertEquals(CommandObject.NEW_SOURCE, command.Command);
        assertEquals("source", command.stringArgs[0]);

        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        Path wav = tempDir.resolve("test.wav");
        Files.write(wav, wavBytes());
        try {
            system.initialize();
            String name = system.quickPlay(
                    false,
                    wav.toUri().toURL(),
                    "test.wav",
                    false,
                    0.0F,
                    0.0F,
                    0.0F,
                    SoundSystemConfig.ATTENUATION_NONE,
                    0.03F
            );
            Source source = system.soundLibrary.getSource(name);
            assertNotNull(source);
            assertTrue(system.playing(name));

            source.sourceVolume = 0.2F;
            source.position.x = 5.0F;
            waitForSync();
            assertEquals(0.2F, bridge.engineSource(source.playbackHandle()).volume(), 0.001F);
            assertEquals(new AudioPosition(5.0F, 0.0F, 0.0F), bridge.engineSource(source.playbackHandle()).position());

            assertTrue(system.CommandQueue(new CommandObject(CommandObject.SET_VOLUME, name, 0.4F)));
            assertEquals(0.4F, source.sourceVolume);
        } finally {
            system.cleanup();
        }
    }

    @Test
    void legacyCodecRegistrationRemainsUsable() throws Exception {
        SoundSystemConfig.setCodec("tst", SilenceCodec.class);
        assertTrue(SoundSystemConfig.getCodec("sound.tst") instanceof SilenceCodec);

        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        Path data = tempDir.resolve("sound.tst");
        Files.write(data, new byte[] {1, 2, 3});
        try {
            system.initialize();
            String name = system.quickPlay(
                    false,
                    data.toUri().toURL(),
                    "sound.tst",
                    false,
                    0.0F,
                    0.0F,
                    0.0F,
                    SoundSystemConfig.ATTENUATION_NONE,
                    0.03F
            );
            assertTrue(system.playing(name));
        } finally {
            system.cleanup();
        }
    }

    @Test
    void rawDataStreamCompatibilityPathWorks() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        try {
            system.initialize();
            AudioFormat format = new AudioFormat(44_100, 16, 1, true, false);
            system.rawDataStream(format, false, "raw", 0.0F, 0.0F, 0.0F,
                    SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            system.feedRawAudioData("raw", new byte[256]);
            system.flush("raw");
            assertTrue(system.playing("raw"));
        } finally {
            system.cleanup();
        }
    }

    @Test
    void noArgConstructorAutoInitializesInstalledBridge() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        LegacyBridges.install(bridge);
        try {
            SoundSystem system = new SoundSystem();
            assertTrue(SoundSystem.initialized());
            assertEquals(AudioEngineState.RUNNING, engine.state());
            system.cleanup();
        } finally {
            LegacyBridges.clear();
        }
    }

    @Test
    void newSourceDefersPlaybackUntilPlayIsCalled() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        Path wav = tempDir.resolve("delayed.wav");
        Files.write(wav, wavBytes());
        try {
            system.initialize();
            system.newSource(false, "delayed", wav.toUri().toURL(), "delayed.wav", false,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            Source source = system.soundLibrary.getSource("delayed");
            assertNotNull(source);
            assertNull(source.playbackHandle());
            assertFalse(system.playing("delayed"));

            system.setVolume("delayed", 0.3F);
            system.setPitch("delayed", 0.8F);
            system.play("delayed");
            assertTrue(system.playing("delayed"));
            assertEquals(0.3F, bridge.engineSource(source.playbackHandle()).volume(), 0.001F);
            assertEquals(0.8F, bridge.engineSource(source.playbackHandle()).pitch(), 0.001F);
        } finally {
            system.cleanup();
        }
    }

    @Test
    void staleLegacyHandlesAreIgnored() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        Path wav = tempDir.resolve("stale.wav");
        Files.write(wav, wavBytes());
        try {
            system.initialize();
            String name = system.quickPlay(false, wav.toUri().toURL(), "stale.wav", false,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            PlaybackHandle handle = system.soundLibrary.getSource(name).playbackHandle();
            system.removeSource(name);

            assertNull(bridge.engineSource(handle));
            assertDoesNotThrow(() -> bridge.stop(handle));
            assertDoesNotThrow(() -> bridge.pause(handle));
            assertDoesNotThrow(() -> bridge.resume(handle));
            assertDoesNotThrow(() -> bridge.setVolume(handle, 0.5F));
            assertDoesNotThrow(() -> bridge.setPitch(handle, 1.0F));
            assertDoesNotThrow(() -> bridge.setPosition(handle, 1.0F, 2.0F, 3.0F));
            assertDoesNotThrow(() -> bridge.setLooping(handle, true));
        } finally {
            system.cleanup();
        }
    }

    @Test
    void removeSourceCleansUpTheLegacySource() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        Path wav = tempDir.resolve("cleanup.wav");
        Files.write(wav, wavBytes());
        try {
            system.initialize();
            String name = system.quickPlay(false, wav.toUri().toURL(), "cleanup.wav", false,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            Source source = system.soundLibrary.getSource(name);
            assertNotNull(source.playbackHandle());
            assertTrue(source.active());

            system.removeSource(name);

            assertNull(system.soundLibrary.getSource(name));
            assertNull(source.playbackHandle());
            assertFalse(source.active());
            assertFalse(source.playing());
        } finally {
            system.cleanup();
        }
    }

    @Test
    void aSourceMarkedRemovedStopsPlaying() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        Path wav = tempDir.resolve("removed.wav");
        Files.write(wav, wavBytes());
        try {
            system.initialize();
            system.newStreamingSource(false, "removed", wav.toUri().toURL(), "removed.wav", true,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            system.play("removed");
            Source source = system.soundLibrary.getSource("removed");
            assertTrue(system.playing("removed"));

            source.removed = true;
            waitForSync();

            assertFalse(system.playing("removed"));
            assertNull(source.playbackHandle());
            system.play("removed");
            assertNull(source.playbackHandle(), "a removed source must not be started again");
        } finally {
            system.cleanup();
        }
    }

    @Test
    void stopThenPlayStartsTheSourceAgain() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        Path wav = tempDir.resolve("again.wav");
        Files.write(wav, wavBytes());
        try {
            system.initialize();
            system.newSource(false, "again", wav.toUri().toURL(), "again.wav", false,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            system.play("again");
            Source source = system.soundLibrary.getSource("again");
            PlaybackHandle first = source.playbackHandle();
            assertNotNull(first);

            system.stop("again");

            assertNull(source.playbackHandle());
            assertFalse(system.playing("again"));

            system.play("again");

            assertNotNull(source.playbackHandle());
            assertNotEquals(first, source.playbackHandle());
            assertTrue(system.playing("again"));
        } finally {
            system.cleanup();
        }
    }

    @Test
    void loopingOggStreamingSourceKeepsPlaying() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        byte[] ogg = oggBytes();
        Path file = tempDir.resolve("loop.ogg");
        Files.write(file, ogg);
        try {
            system.initialize();
            system.newStreamingSource(false, "loop", file.toUri().toURL(), "loop.ogg", true,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            system.play("loop");

            long onePass = decodedLength(ogg);
            for (int i = 0; i < 400 && queuedBytes(backend) <= onePass; i++) {
                engine.update(System.nanoTime());
                engine.executeOnAudioThread(() -> null);
                Thread.sleep(5L);
            }

            assertTrue(queuedBytes(backend) > onePass,
                    "a looping stream must be fed past the end of its first pass");
            assertTrue(system.playing("loop"), "a looping stream must not stop after the first pass");
        } finally {
            system.cleanup();
        }
    }

    @Test
    void legacyCodecStreamCanSeekBackToTheStart() throws Exception {
        SoundSystemConfig.setCodec("cnt", CountingCodec.class);
        URL url = tempDir.resolve("data.cnt").toUri().toURL();
        try (var stream = top.outlands.harmonia.legacy.codec.LegacyCodecAdapter.open(
                SoundSystemConfig.getCodec("data.cnt"), url)) {
            byte[] first = readAll(stream);
            assertEquals(4 * 256, first.length);
            assertEquals(-1, stream.read(new byte[16], 0, 16));

            stream.seekFrames(0);
            assertArrayEquals(first, readAll(stream));

            stream.seekFrames(100);
            assertEquals(100L, stream.positionFrames());
            assertArrayEquals(
                    java.util.Arrays.copyOfRange(first, 200, first.length),
                    readAll(stream)
            );
        }
    }

    @Test
    void aCustomOggCodecRegisteredBeforeConstructionSurvives() throws Exception {
        SoundSystemConfig.setCodec("ogg", SilenceCodec.class);
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var system = new SoundSystem(new DefaultLegacyAudioBridge(engine));
        try {
            system.initialize();

            assertTrue(SoundSystemConfig.getCodec("sound.ogg") instanceof SilenceCodec,
                    "a codec registered before the SoundSystem was constructed must not be overwritten");
        } finally {
            system.cleanup();
            SoundSystemConfig.setCodec("ogg", paulscode.sound.codecs.CodecJOrbis.class);
        }
    }

    @Test
    void failedConstructionStopsTheTickerAndTheEngine() throws Exception {
        var backend = new FailingOpenDeviceBackend(new DummyAudioBackend());
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        LegacyBridges.install(bridge);
        try {
            assertThrows(RuntimeException.class, SoundSystem::new);

            assertEquals(AudioEngineState.CLOSED, engine.state());
            assertNull(LegacyBridges.getInstalled());
            assertFalse(SoundSystem.initialized());
            assertNoThread("paulscode-compatibility-ticker");
            assertNoThread("harmonia-audio-thread");
        } finally {
            LegacyBridges.clear();
        }
    }

    @Test
    void audioEngineIsNotHandedOutAfterCleanup() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        system.initialize();
        assertSame(engine, system.getAudioEngine());

        system.cleanup();

        assertNull(system.getAudioEngine());
        assertEquals(AudioEngineState.CLOSED, engine.state());
    }

    @Test
    void thePaulscodeNormalChannelCountIsApplied() throws Exception {
        int previous = SoundSystemConfig.getNumberNormalChannels();
        SoundSystemConfig.setNumberNormalChannels(1);
        var system = new SoundSystem(new DefaultLegacyBridgeProvider().create());
        Path wav = tempDir.resolve("counts.wav");
        Files.write(wav, wavBytes());
        try {
            system.initialize();
            // Looping, so that neither source ends on its own before the assertion.
            system.newSource(false, "first", wav.toUri().toURL(), "counts.wav", true,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            system.play("first");
            system.newSource(false, "second", wav.toUri().toURL(), "counts.wav", true,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            system.play("second");

            assertFalse(system.playing("first"), "only one normal channel is configured");
            assertTrue(system.playing("second"));
        } finally {
            system.cleanup();
            SoundSystemConfig.setNumberNormalChannels(previous);
        }
    }

    @Test
    void decodedStreamsBlockInsteadOfDroppingSamples() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        try {
            var options = SoundSystem.class.getDeclaredMethod("options", Source.class);
            options.setAccessible(true);

            Source streaming = new Source(false, true, false, "music", new FilenameURL("music.ogg"), null,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F, false);
            Source raw = new Source(new AudioFormat(44_100, 16, 1, true, false), false, "raw",
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);

            assertEquals(StreamingPolicy.BLOCK,
                    ((LegacyPlaybackOptions) options.invoke(system, streaming)).streamingPolicy());
            assertEquals(StreamingPolicy.DROP_OLDEST,
                    ((LegacyPlaybackOptions) options.invoke(system, raw)).streamingPolicy());
        } finally {
            system.cleanup();
        }
    }

    @Test
    void masterVolumeAndListenerReachModernEngine() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var bridge = new DefaultLegacyAudioBridge(engine);
        var system = new SoundSystem(bridge);
        Path wav = tempDir.resolve("master.wav");
        Files.write(wav, wavBytes());
        try {
            system.initialize();
            String name = system.quickPlay(false, wav.toUri().toURL(), "master.wav", false,
                    0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.03F);
            system.setMasterVolume(0.5F);
            system.setListenerPosition(1.0F, 2.0F, 3.0F);
            system.setListenerOrientation(0.0F, 0.0F, -1.0F, 0.0F, 1.0F, 0.0F);
            system.setListenerVelocity(4.0F, 5.0F, 6.0F);
            engine.executeOnAudioThread(() -> null);

            assertEquals(0.5F, engine.getMasterVolume());
            assertTrue(backend.operations().contains("listenerPosition:1.0:2.0:3.0"));
            assertTrue(backend.operations().contains("listenerOrientation:0.0:0.0:-1.0"));
            assertTrue(backend.operations().contains("listenerVelocity:4.0:5.0:6.0"));
            assertTrue(backend.operations().stream().anyMatch(op ->
                    op.startsWith("volume:") && op.endsWith(":0.5")
            ));
        } finally {
            system.cleanup();
        }
    }

    private static byte[] oggBytes() throws Exception {
        try (var input = LegacyApiCompatibilityTest.class.getResourceAsStream("/audio/test-tone.ogg.b64")) {
            if (input == null) {
                throw new IllegalStateException("Missing test-tone.ogg.b64");
            }
            String encoded = new String(input.readAllBytes(), java.nio.charset.StandardCharsets.US_ASCII)
                    .replaceAll("\\s", "");
            return java.util.Base64.getDecoder().decode(encoded);
        }
    }

    private static long decodedLength(byte[] ogg) throws Exception {
        try (var stream = new top.outlands.harmonia.codec.ogg.StbVorbisDecoder()
                .decode(new java.io.ByteArrayInputStream(ogg))) {
            return readAll(stream).length;
        }
    }

    private static byte[] readAll(top.outlands.harmonia.spi.codec.DecodedStream stream) {
        var output = new java.io.ByteArrayOutputStream();
        byte[] chunk = new byte[4_096];
        int read;
        while ((read = stream.read(chunk, 0, chunk.length)) != -1) {
            output.write(chunk, 0, read);
        }
        return output.toByteArray();
    }

    private static long queuedBytes(DummyAudioBackend backend) {
        return backend.operations().stream()
                .filter(op -> op.startsWith("queueStream:"))
                .mapToLong(op -> Long.parseLong(op.substring(op.lastIndexOf(':') + 1)))
                .sum();
    }

    private static byte[] wavBytes() {
        int frames = 128;
        int dataSize = frames * 2;
        var output = new java.io.ByteArrayOutputStream();
        try {
            output.write("RIFF".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            output.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(36 + dataSize).array());
            output.write("WAVE".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            output.write("fmt ".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            output.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(16).array());
            output.write(java.nio.ByteBuffer.allocate(2).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort((short) 1).array());
            output.write(java.nio.ByteBuffer.allocate(2).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort((short) 1).array());
            output.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(22_050).array());
            output.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(22_050 * 2).array());
            output.write(java.nio.ByteBuffer.allocate(2).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort((short) 2).array());
            output.write(java.nio.ByteBuffer.allocate(2).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort((short) 16).array());
            output.write("data".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            output.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(dataSize).array());
            output.write(new byte[dataSize]);
            return output.toByteArray();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void waitForSync() throws InterruptedException {
        Thread.sleep(150L);
    }

    private static void assertNoThread(String name) throws InterruptedException {
        for (int i = 0; i < 200; i++) {
            boolean alive = Thread.getAllStackTraces().keySet().stream()
                    .anyMatch(thread -> thread.isAlive() && name.equals(thread.getName()));
            if (!alive) {
                return;
            }
            Thread.sleep(10L);
        }
        fail("Thread still running: " + name);
    }

    /** A backend whose device cannot be opened, the way a missing or busy sound device fails at startup. */
    private static final class FailingOpenDeviceBackend implements top.outlands.harmonia.spi.backend.AudioBackend {
        private final top.outlands.harmonia.spi.backend.AudioBackend delegate;

        private FailingOpenDeviceBackend(top.outlands.harmonia.spi.backend.AudioBackend delegate) {
            this.delegate = delegate;
        }

        @Override
        public String name() {
            return delegate.name();
        }

        @Override
        public top.outlands.harmonia.spi.backend.BackendDevice openDevice() throws Exception {
            throw new top.outlands.harmonia.api.AudioException("alcOpenDevice failed");
        }

        @Override
        public top.outlands.harmonia.spi.backend.BackendContext createContext(
                top.outlands.harmonia.spi.backend.BackendDevice device,
                top.outlands.harmonia.api.lifecycle.ContextGeneration generation
        ) throws Exception {
            return delegate.createContext(device, generation);
        }

        @Override
        public top.outlands.harmonia.spi.backend.BackendBuffer createBuffer(
                top.outlands.harmonia.spi.backend.BackendContext context,
                top.outlands.harmonia.api.audio.AudioBuffer buffer
        ) throws Exception {
            return delegate.createBuffer(context, buffer);
        }

        @Override
        public top.outlands.harmonia.spi.backend.BackendChannel createChannel(
                top.outlands.harmonia.spi.backend.BackendContext context,
                top.outlands.harmonia.spi.backend.BackendBuffer buffer,
                top.outlands.harmonia.api.playback.PlaybackRequest request
        ) throws Exception {
            return delegate.createChannel(context, buffer, request);
        }

        @Override
        public top.outlands.harmonia.spi.backend.BackendStreamingChannel createStreamingChannel(
                top.outlands.harmonia.spi.backend.BackendContext context,
                top.outlands.harmonia.api.format.PcmFormat format,
                top.outlands.harmonia.api.playback.PlaybackRequest request
        ) throws Exception {
            return delegate.createStreamingChannel(context, format, request);
        }
    }

    public static class CountingCodec implements ICodec {
        private static final int BUFFERS = 4;
        private final AudioFormat format = new AudioFormat(44_100, 16, 1, true, false);
        private int produced;

        @Override
        public void reverseByteOrder(boolean reverse) {
        }

        @Override
        public boolean initialize(URL url) {
            produced = 0;
            return true;
        }

        @Override
        public boolean initialized() {
            return true;
        }

        @Override
        public SoundBuffer read() {
            if (produced >= BUFFERS) {
                return null;
            }
            byte[] data = new byte[256];
            for (int i = 0; i < data.length; i++) {
                data[i] = (byte) (produced * 31 + i);
            }
            produced++;
            return new SoundBuffer(data, format);
        }

        @Override
        public SoundBuffer readAll() {
            return read();
        }

        @Override
        public boolean endOfStream() {
            return produced >= BUFFERS;
        }

        @Override
        public void cleanup() {
        }

        @Override
        public AudioFormat getAudioFormat() {
            return format;
        }
    }

    public static class SilenceCodec implements ICodec {
        private boolean initialized;
        private AudioFormat format = new AudioFormat(44_100, 16, 1, true, false);

        @Override
        public void reverseByteOrder(boolean reverse) {
        }

        @Override
        public boolean initialize(URL url) {
            initialized = true;
            return true;
        }

        @Override
        public boolean initialized() {
            return initialized;
        }

        @Override
        public SoundBuffer read() {
            return new SoundBuffer(new byte[256], format);
        }

        @Override
        public SoundBuffer readAll() {
            return new SoundBuffer(new byte[256], format);
        }

        @Override
        public boolean endOfStream() {
            return true;
        }

        @Override
        public void cleanup() {
            initialized = false;
        }

        @Override
        public AudioFormat getAudioFormat() {
            return format;
        }
    }
}
