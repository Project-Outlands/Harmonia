package top.outlands.harmonia.openal;

import org.junit.jupiter.api.Test;
import org.lwjgl.openal.AL10;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.audio.DistanceAttenuation;
import top.outlands.harmonia.api.audio.RolloffModel;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.ContextGeneration;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.spi.backend.BackendStreamingChannel;
import top.outlands.harmonia.testkit.SilencePcmStream;

import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OpenALDistanceTest {
    @Test
    void linearGainFadesToSilenceAtTheFadeDistance() {
        RolloffModel fade = new RolloffModel(64.0F);

        assertEquals(1.0F, DistanceAttenuation.gain(AttenuationModel.LINEAR, fade, 0.0F), 1.0E-6F);
        assertEquals(0.75F, DistanceAttenuation.gain(AttenuationModel.LINEAR, fade, 16.0F), 1.0E-6F);
        assertEquals(0.5F, DistanceAttenuation.gain(AttenuationModel.LINEAR, fade, 32.0F), 1.0E-6F);
        assertEquals(0.0F, DistanceAttenuation.gain(AttenuationModel.LINEAR, fade, 64.0F), 1.0E-6F);
        assertEquals(0.0F, DistanceAttenuation.gain(AttenuationModel.LINEAR, fade, 200.0F), 1.0E-6F);
    }

    @Test
    void noneNeverAttenuatesAndTheRolloffModelsUseTheReferenceDistance() {
        RolloffModel rolloff = new RolloffModel(2.0F);

        assertEquals(1.0F, DistanceAttenuation.gain(AttenuationModel.NONE, rolloff, 500.0F), 1.0E-6F);
        assertEquals(1.0F, DistanceAttenuation.gain(AttenuationModel.INVERSE, rolloff, 0.5F), 1.0E-6F);
        assertEquals(1.0F / 3.0F, DistanceAttenuation.gain(AttenuationModel.INVERSE, rolloff, 2.0F), 1.0E-6F);
        assertEquals(0.25F, DistanceAttenuation.gain(AttenuationModel.EXPONENTIAL, rolloff, 2.0F), 1.0E-6F);
        assertEquals(1.0F, DistanceAttenuation.gain(AttenuationModel.EXPONENTIAL, new RolloffModel(0.0F), 50.0F), 1.0E-6F);
    }

    /**
     * A record fades as the listener walks away, and a non-positional sound playing next to it does not change
     * that: OpenAL's own distance model is context-wide and used to be reset by whichever source set it last.
     */
    @Test
    void listenerMovementFadesOnlyThePositionedChannels() throws Exception {
        var backend = new OpenALBackend();
        var device = backend.openDevice();
        var context = backend.createContext(device, ContextGeneration.initial());
        try {
            var format = new PcmFormat(44_100, 1, 16, ByteOrder.LITTLE_ENDIAN, true);
            var request = PlaybackRequest.stream(SilencePcmStream.defaultSilence(4_096), StreamingPolicy.DROP_OLDEST);
            var record = backend.createStreamingChannel(context, format, request);
            var music = backend.createStreamingChannel(context, format, request);
            try {
                record.setPosition(new AudioPosition(0.0F, 0.0F, 0.0F));
                record.setAttenuation(AttenuationModel.LINEAR);
                record.setRolloff(new RolloffModel(64.0F));
                record.setVolume(1.0F);
                music.setAttenuation(AttenuationModel.NONE);
                music.setVolume(1.0F);

                assertEquals(1.0F, gainOf(record), 1.0E-4F);

                context.setListenerPosition(32.0F, 0.0F, 0.0F);
                assertEquals(0.5F, gainOf(record), 1.0E-4F);
                assertEquals(1.0F, gainOf(music), 1.0E-4F);

                context.setListenerPosition(64.0F, 0.0F, 0.0F);
                assertEquals(0.0F, gainOf(record), 1.0E-4F);

                context.setListenerPosition(0.0F, 0.0F, 0.0F);
                assertEquals(1.0F, gainOf(record), 1.0E-4F);

                record.setRelative(true);
                context.setListenerPosition(32.0F, 0.0F, 0.0F);
                assertEquals(1.0F, gainOf(record), 1.0E-4F);
            } finally {
                record.close();
                music.close();
            }
        } finally {
            context.close();
            device.close();
        }
    }

    private static float gainOf(BackendStreamingChannel channel) {
        return AL10.alGetSourcef(((OpenALStreamingChannel) channel).pointer(), AL10.AL_GAIN);
    }
}
