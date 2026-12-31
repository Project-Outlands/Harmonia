package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.audio.AudioVelocity;
import top.outlands.harmonia.api.audio.PlaybackState;
import top.outlands.harmonia.api.audio.RolloffModel;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.AudioEngineEvent;
import top.outlands.harmonia.api.lifecycle.StopReason;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.stream.PcmStream;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.DummyAudioBackend;
import top.outlands.harmonia.testkit.SilencePcmStream;

import java.io.ByteArrayInputStream;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The engine keeps static and streaming sources in separate pools, the way Paulscode and current vanilla do, and
 * the two together never exceed their limits. What happens when a pool is full is the interesting part: an audible
 * stream is never replaced, a static source that cannot be heard goes first, and a source that asked for priority
 * is left alone.
 */
class ChannelLimitTest {
    private static final PcmFormat FORMAT = new PcmFormat(44_100, 1, 16, ByteOrder.LITTLE_ENDIAN, true);
    private static final AudioPosition ORIGIN = AudioPosition.ZERO;
    private static final AudioPosition FAR_AWAY = new AudioPosition(100.0F, 0.0F, 0.0F);

    @Test
    void theStaticPoolReplacesTheQuietestSource() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[0]), 64, 2, 1);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var audible = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var inaudible = engine.play(staticSound(FAR_AWAY, AttenuationModel.LINEAR, new RolloffModel(4.0F), 0.0F));
            var newcomer = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));

            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(inaudible, StopReason.CHANNEL_LIMIT)));
            assertEquals(PlaybackState.PLAYING, engine.source(audible).state());
            assertEquals(PlaybackState.PLAYING, engine.source(newcomer).state());
            assertThrows(AudioException.class, () -> engine.source(inaudible));
        } finally {
            engine.close();
        }
    }

    @Test
    void anAudibleStreamIsNeverReplaced() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[0]), 64, 1, 1);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var music = engine.play(streamSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var effect = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var secondStream = engine.play(streamSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));

            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(secondStream, StopReason.CHANNEL_LIMIT)));
            assertEquals(PlaybackState.PLAYING, engine.source(music).state());
            assertEquals(PlaybackState.PLAYING, engine.source(effect).state());
            assertThrows(AudioException.class, () -> engine.source(secondStream));
        } finally {
            engine.close();
        }
    }

    @Test
    void anInaudibleStreamMakesRoomForANewStream() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[0]), 64, 1, 1);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var effect = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var distantRecord = engine.play(streamSound(FAR_AWAY, AttenuationModel.LINEAR, new RolloffModel(4.0F), 0.0F));
            var record = engine.play(streamSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));

            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(distantRecord, StopReason.CHANNEL_LIMIT)));
            assertEquals(PlaybackState.PLAYING, engine.source(record).state());
            assertEquals(PlaybackState.PLAYING, engine.source(effect).state());
            assertThrows(AudioException.class, () -> engine.source(distantRecord));
        } finally {
            engine.close();
        }
    }

    @Test
    void aStreamMayUseAStaticSlotThatIsFree() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[0]), 64, 2, 1);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var music = engine.play(streamSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            // The streaming pool holds one; the second stream takes a static slot nobody is using.
            var secondStream = engine.play(streamSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            assertEquals(PlaybackState.PLAYING, engine.source(secondStream).state());

            // Two static slots, one of them borrowed by the second stream: the effects share what is left.
            var firstEffect = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var secondEffect = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var thirdEffect = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));

            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(firstEffect, StopReason.CHANNEL_LIMIT)));
            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(secondEffect, StopReason.CHANNEL_LIMIT)));
            assertEquals(PlaybackState.PLAYING, engine.source(music).state());
            assertEquals(PlaybackState.PLAYING, engine.source(secondStream).state());
            assertEquals(PlaybackState.PLAYING, engine.source(thirdEffect).state());
            assertEquals(3, engine.snapshot().activeSources());
        } finally {
            engine.close();
        }
    }

    @Test
    void aStreamBorrowingAStaticSlotLeavesNoRoomForAStaticSource() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[0]), 64, 1, 1);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var music = engine.play(streamSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var secondStream = engine.play(streamSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var newcomer = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));

            // One static and one streaming channel: the second stream holds the static slot, and both streams can
            // be heard, so the static source is refused rather than taking a channel away from either of them.
            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(newcomer, StopReason.CHANNEL_LIMIT)));
            assertEquals(PlaybackState.PLAYING, engine.source(music).state());
            assertEquals(PlaybackState.PLAYING, engine.source(secondStream).state());
            assertThrows(AudioException.class, () -> engine.source(newcomer));
            assertEquals(2, engine.snapshot().activeSources());
        } finally {
            engine.close();
        }
    }

    @Test
    void anInaudibleStreamGivesABorrowedStaticSlotBack() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[0]), 64, 1, 1);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var music = engine.play(streamSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var distantRecord = engine.play(streamSound(FAR_AWAY, AttenuationModel.LINEAR, new RolloffModel(4.0F), 0.0F));
            var effect = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));

            // The record borrowed the only static slot and cannot be heard from here, so the effect gets it.
            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(distantRecord, StopReason.CHANNEL_LIMIT)));
            assertEquals(PlaybackState.PLAYING, engine.source(music).state());
            assertEquals(PlaybackState.PLAYING, engine.source(effect).state());
            assertThrows(AudioException.class, () -> engine.source(distantRecord));
            assertEquals(2, engine.snapshot().activeSources());
        } finally {
            engine.close();
        }
    }

    @Test
    void aSourceThatAskedForPriorityIsNeverReplaced() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[0]), 64, 1, 1);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var kept = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 1.0F));
            var newcomer = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));

            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(newcomer, StopReason.CHANNEL_LIMIT)));
            assertEquals(PlaybackState.PLAYING, engine.source(kept).state());
            assertThrows(AudioException.class, () -> engine.source(newcomer));
        } finally {
            engine.close();
        }
    }

    @Test
    void priorityCanBeChangedWhilePlaying() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[0]), 64, 1, 1);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        try {
            engine.initialize();
            var kept = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));
            var source = engine.source(kept);
            assertEquals(0.0F, source.priority());
            assertThrows(IllegalArgumentException.class, () -> source.setPriority(Float.NaN));

            source.setPriority(1.0F);
            engine.executeOnAudioThread(() -> null);
            var refused = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));

            assertEquals(1.0F, source.priority());
            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(refused, StopReason.CHANNEL_LIMIT)));
            assertEquals(PlaybackState.PLAYING, engine.source(kept).state());

            source.setPriority(0.0F);
            engine.executeOnAudioThread(() -> null);
            var newcomer = engine.play(staticSound(ORIGIN, AttenuationModel.NONE, RolloffModel.DEFAULT, 0.0F));

            assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(kept, StopReason.CHANNEL_LIMIT)));
            assertEquals(PlaybackState.PLAYING, engine.source(newcomer).state());
        } finally {
            engine.close();
        }
    }

    private static PlaybackRequest staticSound(
            AudioPosition position,
            AttenuationModel attenuation,
            RolloffModel rolloff,
            float priority
    ) {
        return request(new SilencePcmStream(FORMAT, 4_096), false, position, attenuation, rolloff, priority);
    }

    private static PlaybackRequest streamSound(
            AudioPosition position,
            AttenuationModel attenuation,
            RolloffModel rolloff,
            float priority
    ) {
        return request(new EndlessSilenceStream(), true, position, attenuation, rolloff, priority);
    }

    private static PlaybackRequest request(
            PcmStream stream,
            boolean streaming,
            AudioPosition position,
            AttenuationModel attenuation,
            RolloffModel rolloff,
            float priority
    ) {
        return new PlaybackRequest(
                null,
                stream,
                streaming,
                false,
                1.0F,
                1.0F,
                position,
                AudioVelocity.ZERO,
                attenuation,
                rolloff,
                priority,
                "master",
                false,
                StreamingPolicy.DROP_OLDEST
        );
    }

    /** Never reaches the end, so a stream built on it holds its voice until it is stopped or replaced. */
    private static final class EndlessSilenceStream implements PcmStream {
        private boolean open = true;

        @Override
        public PcmFormat format() {
            return FORMAT;
        }

        @Override
        public int read(byte[] target, int offset, int length) {
            if (!open) {
                return -1;
            }
            Arrays.fill(target, offset, offset + length, (byte) 0);
            return length;
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public void close() {
            open = false;
        }
    }
}
