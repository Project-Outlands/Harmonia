package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.AudioEngine;
import top.outlands.harmonia.api.AudioEngineState;
import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.audio.AudioVelocity;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.PlaybackState;
import top.outlands.harmonia.api.audio.RolloffModel;
import top.outlands.harmonia.api.lifecycle.*;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.testkit.AudioTestFixtures;
import top.outlands.harmonia.testkit.DummyAudioBackend;
import top.outlands.harmonia.testkit.SilencePcmStream;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class DefaultAudioEngineTest {
    @Test
    void initializeTransitionsToRunningAndPublishesEvents() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);

        assertEquals(AudioEngineState.NEW, engine.state());
        engine.initialize();

        assertEquals(AudioEngineState.RUNNING, engine.state());
        assertEquals(1, backend.devicesOpened());
        assertEquals(1, backend.contextsCreated());
        assertTrue(events.contains(new AudioEngineEvent.EngineStateChangedEvent(
                AudioEngineState.NEW, AudioEngineState.INITIALIZING)));
        assertTrue(events.contains(new AudioEngineEvent.EngineStateChangedEvent(
                AudioEngineState.INITIALIZING, AudioEngineState.RUNNING)));

        engine.close();
    }

    @Test
    void playPcmCreatesChannelAndPublishesPlaybackEvents() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        engine.initialize();

        var handle = engine.play(PlaybackRequest.pcm(SilencePcmStream.defaultSilence(128)));
        var source = engine.source(handle);

        assertEquals(PlaybackState.PLAYING, source.state());
        assertEquals(1, backend.buffersCreated());
        assertEquals(1, backend.channelsCreated());
        assertTrue(backend.operations().contains("play:" + handle.channelId().value()));
        assertTrue(events.contains(new AudioEngineEvent.PlaybackStartedEvent(handle)));

        engine.stop(handle);

        assertEquals(PlaybackState.STOPPED, source.state());
        assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(handle, StopReason.USER_REQUESTED)));
        assertThrows(AudioException.class, () -> engine.source(handle));
        engine.close();
    }

    @Test
    void finishedStaticSourcesAreRemovedOnUpdate() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        engine.initialize();

        var handle = engine.play(PlaybackRequest.pcm(SilencePcmStream.defaultSilence(64)));
        var source = engine.source(handle);
        backend.finishStaticChannels();

        engine.update(0L);
        engine.executeOnAudioThread(() -> null);

        assertEquals(PlaybackState.STOPPED, source.state());
        assertThrows(AudioException.class, () -> engine.source(handle));
        assertTrue(events.contains(new AudioEngineEvent.PlaybackStoppedEvent(handle, StopReason.PLAYBACK_ENDED)));
        engine.close();
    }

    @Test
    void streamingChannelsAreNeverAskedToLoop() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        engine.initialize();

        var streaming = engine.play(PlaybackRequest.stream(
                SilencePcmStream.defaultSilence(4_096),
                StreamingPolicy.DROP_OLDEST,
                true
        ));
        var staticSource = engine.play(new PlaybackRequest(
                null,
                SilencePcmStream.defaultSilence(64),
                false,
                true,
                1.0F,
                1.0F,
                AudioPosition.ZERO,
                AudioVelocity.ZERO,
                AttenuationModel.NONE,
                RolloffModel.DEFAULT,
                0.0F,
                "master",
                false,
                StreamingPolicy.DROP_OLDEST
        ));
        engine.source(streaming).setLooping(true);
        engine.source(staticSource).setLooping(false);
        engine.executeOnAudioThread(() -> null);

        var operations = backend.operations();
        assertTrue(operations.stream().noneMatch(op -> op.startsWith("loopingStream:")));
        assertTrue(operations.contains("looping:" + staticSource.channelId().value() + ":true"));
        assertTrue(operations.contains("looping:" + staticSource.channelId().value() + ":false"));
        engine.close();
    }

    @Test
    void commandsRejectedByAFullQueueAreCountedAsDropped() throws Exception {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend, key -> new ByteArrayInputStream(new byte[0]), 1);
        var audioThreadBusy = new CountDownLatch(1);
        var releaseAudioThread = new CountDownLatch(1);
        try {
            engine.initialize();
            var source = engine.source(engine.play(PlaybackRequest.pcm(SilencePcmStream.defaultSilence(64))));

            var blocker = engine.submit(() -> {
                audioThreadBusy.countDown();
                releaseAudioThread.await();
                return null;
            });
            assertTrue(audioThreadBusy.await(5, TimeUnit.SECONDS));
            for (int i = 0; i < 16; i++) {
                source.setVolume(0.5F);
            }

            assertTrue(engine.snapshot().droppedCommands() > 0);

            releaseAudioThread.countDown();
            blocker.get(5, TimeUnit.SECONDS);
        } finally {
            releaseAudioThread.countDown();
            engine.close();
        }
    }

    @Test
    void sourceCommandsAreSerializedInOrder() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        engine.initialize();

        var handle = engine.play(PlaybackRequest.pcm(SilencePcmStream.defaultSilence(64)));
        var source = engine.source(handle);
        source.setVolume(0.25F);
        source.setPitch(0.5F);
        source.setPosition(new AudioPosition(1.0F, 2.0F, 3.0F));
        engine.executeOnAudioThread(() -> null);

        assertEquals(0.25F, source.volume());
        assertEquals(0.5F, source.pitch());
        assertEquals(new AudioPosition(1.0F, 2.0F, 3.0F), source.position());
        assertTrue(backend.operations().indexOf("volume:" + handle.channelId().value() + ":0.25")
                < backend.operations().indexOf("pitch:" + handle.channelId().value() + ":0.5"));

        engine.close();
    }

    @Test
    void pauseAndResumeUpdatePlaybackState() {
        var engine = AudioTestFixtures.newEngine(new DummyAudioBackend());
        engine.initialize();

        var handle = engine.play(PlaybackRequest.pcm(SilencePcmStream.defaultSilence(64)));
        var source = engine.source(handle);

        engine.pause(handle);
        assertEquals(PlaybackState.PAUSED, source.state());

        engine.resume(handle);
        assertEquals(PlaybackState.PLAYING, source.state());
        engine.close();
    }

    @Test
    void suspendStopsSourcesAndResumeEngineReturnsToRunning() {
        var engine = AudioTestFixtures.newEngine(new DummyAudioBackend());
        engine.initialize();

        var handle = engine.play(PlaybackRequest.pcm(SilencePcmStream.defaultSilence(64)));
        var source = engine.source(handle);

        engine.suspend();
        assertEquals(AudioEngineState.SUSPENDED, engine.state());
        assertEquals(PlaybackState.STOPPED, source.state());

        engine.resumeEngine();
        assertEquals(AudioEngineState.RUNNING, engine.state());
        engine.close();
    }

    @Test
    void reloadIncrementsGenerationAndInvalidatesHandles() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        var events = new CopyOnWriteArrayList<AudioEngineEvent>();
        engine.addListener(events::add);
        engine.initialize();

        var oldGeneration = engine.contextGeneration();
        var handle = engine.play(PlaybackRequest.pcm(SilencePcmStream.defaultSilence(64)));

        engine.reload(ReloadReason.MANUAL);

        assertNotEquals(oldGeneration, engine.contextGeneration());
        assertEquals(2, backend.contextsCreated());
        assertTrue(events.contains(new AudioEngineEvent.ContextRecreatedEvent(engine.contextGeneration())));
        assertThrows(AudioException.class, () -> engine.source(handle));
        engine.close();
    }

    @Test
    void closeIsIdempotentAndClosesBackendResources() {
        var backend = new DummyAudioBackend();
        var engine = AudioTestFixtures.newEngine(backend);
        engine.initialize();

        engine.close();
        engine.close();

        assertEquals(AudioEngineState.CLOSED, engine.state());
        assertTrue(backend.operations().contains("closeContext:1"));
        assertTrue(backend.operations().contains("closeDevice"));
        assertThrows(AudioException.class, () -> engine.play(PlaybackRequest.pcm(SilencePcmStream.defaultSilence(8))));
    }

    @Test
    void backendFailureMovesEngineToFailed() {
        var backend = new DummyAudioBackend();
        backend.failOpenDevice(true);
        var engine = AudioTestFixtures.newEngine(backend);

        assertThrows(AudioException.class, engine::initialize);
        assertEquals(AudioEngineState.FAILED, engine.state());

        engine.close();
        assertEquals(AudioEngineState.CLOSED, engine.state());
    }

    @Test
    void audioThreadTasksRunOnOneDedicatedThread() {
        var engine = AudioTestFixtures.newEngine(new DummyAudioBackend());
        engine.initialize();
        Set<Thread> threads = ConcurrentHashMap.newKeySet();

        engine.executeOnAudioThread(() -> {
            threads.add(Thread.currentThread());
            return null;
        });
        engine.executeOnAudioThread(() -> {
            threads.add(Thread.currentThread());
            return null;
        });

        assertEquals(1, threads.size());
        assertFalse(threads.contains(Thread.currentThread()));
        engine.close();
    }
}
