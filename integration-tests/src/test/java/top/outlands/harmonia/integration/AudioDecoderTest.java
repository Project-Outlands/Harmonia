package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.format.PcmEncoding;
import top.outlands.harmonia.codec.DecoderRegistry;
import top.outlands.harmonia.codec.wav.WavDecoder;
import top.outlands.harmonia.codec.ogg.StbVorbisDecoder;

import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.*;

class AudioDecoderTest {
    @Test
    void decoderRegistryLoadsWavAndOggProviders() {
        var registry = new DecoderRegistry();
        assertTrue(registry.extensions().contains("wav"));
        assertTrue(registry.extensions().contains("ogg"));
    }

    @Test
    void decodesGeneratedWav() throws Exception {
        byte[] wav = TestAudioResources.wavMono16(128, 22_050);
        try (var stream = new WavDecoder().decode(new ByteArrayInputStream(wav))) {
            assertEquals(22_050, stream.format().sampleRate());
            assertEquals(1, stream.format().channels());
            assertEquals(16, stream.format().bitsPerSample());
            assertEquals(PcmEncoding.PCM_SIGNED, stream.format().encoding());
            assertEquals(128L, stream.lengthFrames());

            byte[] pcm = new byte[256];
            assertEquals(256, stream.read(pcm, 0, pcm.length));
            assertEquals(128L, stream.positionFrames());
            assertEquals(-1, stream.read(pcm, 0, pcm.length));

            stream.seekFrames(64);
            assertEquals(64L, stream.positionFrames());
        }
    }

    @Test
    void decodesOggWithStbVorbis() throws Exception {
        byte[] ogg = TestAudioResources.oggTone();
        try (var stream = new StbVorbisDecoder().decode(new ByteArrayInputStream(ogg))) {
            assertEquals(44_100, stream.format().sampleRate());
            assertEquals(1, stream.format().channels());
            assertEquals(16, stream.format().bitsPerSample());
            assertEquals(PcmEncoding.PCM_SIGNED, stream.format().encoding());
            assertTrue(stream.lengthFrames() > 0);

            byte[] pcm = new byte[4096];
            int read = stream.read(pcm, 0, pcm.length);
            assertTrue(read > 0);
            assertTrue(stream.positionFrames() > 0);

            stream.seekFrames(0);
            assertEquals(0L, stream.positionFrames());
        }
    }
}
