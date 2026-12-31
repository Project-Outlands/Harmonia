package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.audio.AudioSource;
import top.outlands.harmonia.api.audio.PlaybackState;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.ContextGeneration;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.codec.ogg.StbVorbisDecoder;
import top.outlands.harmonia.codec.wav.WavDecoder;
import top.outlands.harmonia.openal.OpenALBackend;
import top.outlands.harmonia.spi.codec.DecodedStream;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.SilencePcmStream;

import java.io.ByteArrayInputStream;
import java.nio.ByteOrder;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenALStreamingTest {
    @Test
    void streamsOggThroughRealOpenAlQueue() throws Exception {
        var resources = Map.of("sounds/stream.ogg", TestAudioResources.oggTone());
        var backend = new OpenALBackend();
        var engine = AudioTestFixtures.newEngine(backend, TestAudioResources.resolver(resources));
        try {
            engine.initialize();
            var handle = engine.play(PlaybackRequest.streamingResource(
                    AudioResourceKey.minecraft("sounds/stream.ogg"),
                    StreamingPolicy.DROP_OLDEST
            ));
            AudioSource source = engine.source(handle);

            for (int i = 0; i < 400 && source.state() != PlaybackState.STOPPED; i++) {
                engine.update(System.nanoTime());
                engine.executeOnAudioThread(() -> null);
                Thread.sleep(2L);
            }

            assertEquals(PlaybackState.STOPPED, source.state());
            assertTrue(backend.statistics().channelsCreated() >= 1);
        } finally {
            engine.close();
        }
    }

    /**
     * The 0.1 s tone the review used: with the decoder reading a megabyte ahead, turning looping off used to let
     * the later passes that were already buffered play for about 21 s.
     */
    @Test
    void disablingLoopingStopsShortOggAtTheCurrentPass() throws Exception {
        var ogg = new StbVorbisDecoder().decode(new ByteArrayInputStream(TestAudioResources.oggTone()));
        checkLoopChange(ogg, true);
    }

    @Test
    void disablingLoopingFinishesOnlyTheCurrentWavPass() throws Exception {
        checkLoopChange(oneSecondWav(), true);
    }

    @Test
    void enablingLoopingAfterDecoderEofKeepsWavPlaying() throws Exception {
        checkLoopChange(oneSecondWav(), false);
    }

    private static DecodedStream oneSecondWav() throws Exception {
        return new WavDecoder().decode(new ByteArrayInputStream(TestAudioResources.wavMono16(22_050, 22_050)));
    }

    /**
     * Flips looping half way into a pass, with the default buffers and real playback speed: the pass that is
     * playing has to be played to its end, and nothing of the pass after it. Turning looping on instead has to
     * keep the stream going past the end of the pass, even though the decoder is already at the end of the file.
     */
    private static void checkLoopChange(DecodedStream stream, boolean initiallyLooping) throws Exception {
        long passMillis = 1000L * stream.lengthFrames() / stream.format().sampleRate();
        var engine = AudioTestFixtures.newEngine(new OpenALBackend());
        try {
            engine.initialize();
            var source = engine.source(engine.play(PlaybackRequest.stream(stream, StreamingPolicy.BLOCK, initiallyLooping)));
            pumpFor(engine, passMillis / 2);
            assertEquals(PlaybackState.PLAYING, source.state());
            if (!initiallyLooping) {
                assertEquals(stream.lengthFrames(), stream.positionFrames(), "decoder must already be at EOF");
            }
            source.setLooping(!initiallyLooping);
            pumpFor(engine, passMillis / 4);
            assertEquals(PlaybackState.PLAYING, source.state(), "the pass that is playing must not be cut short");
            pumpFor(engine, passMillis);
            assertEquals(initiallyLooping ? PlaybackState.STOPPED : PlaybackState.PLAYING, source.state(),
                    "playback must follow the pass that is playing, not the read-ahead");
        } finally {
            engine.close();
        }
    }

    private static void pumpFor(AudioEngine engine, long millis) throws Exception {
        long deadline = System.nanoTime() + millis * 1_000_000L;
        do {
            engine.update(System.nanoTime());
            engine.executeOnAudioThread(() -> null);
            Thread.sleep(5L);
        } while (System.nanoTime() < deadline);
    }

    /**
     * A looping request must not turn into AL_LOOPING on the queued source: OpenAL Soft then reports no processed
     * buffers and rejects alSourceUnqueueBuffers, so the queue stalls instead of recycling.
     */
    @Test
    void loopingStreamingChannelStillRecyclesBuffers() throws Exception {
        var backend = new OpenALBackend();
        var device = backend.openDevice();
        var context = backend.createContext(device, ContextGeneration.initial());
        try {
            var channel = backend.createStreamingChannel(
                    context,
                    new PcmFormat(44_100, 1, 16, ByteOrder.LITTLE_ENDIAN, true),
                    PlaybackRequest.stream(SilencePcmStream.defaultSilence(4_096), StreamingPolicy.DROP_OLDEST, true)
            );
            try {
                channel.setLooping(true);
                byte[] chunk = new byte[channel.bufferSize()];
                for (int i = 0; i < channel.bufferCount(); i++) {
                    assertEquals(chunk.length, channel.queue(chunk, 0, chunk.length));
                }
                channel.play();

                int processed = 0;
                for (int i = 0; i < 100 && processed == 0; i++) {
                    Thread.sleep(50L);
                    processed = channel.processedBuffers();
                }

                assertTrue(processed > 0, "a looping streaming channel must still recycle its buffers");
            } finally {
                channel.close();
            }
        } finally {
            context.close();
            device.close();
        }
    }
}
