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
import top.outlands.harmonia.openal.OpenALBackend;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.SilencePcmStream;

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
