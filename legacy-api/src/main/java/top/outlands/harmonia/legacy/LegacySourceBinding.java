package top.outlands.harmonia.legacy;

import paulscode.sound.Source;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.audio.AudioSource;
import top.outlands.harmonia.api.audio.AudioVelocity;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.RolloffModel;
import top.outlands.harmonia.api.playback.PlaybackHandle;

import java.util.Map;

public final class LegacySourceBinding {
    private LegacySourceBinding() {
    }

    public static void sync(Map<String, Source> sources, LegacyAudioBridge bridge) {
        for (Source source : sources.values()) {
            // Read the handle once: another thread may remove and clean up the source while this loop runs.
            PlaybackHandle handle = source.playbackHandle();
            if (handle == null) {
                continue;
            }
            if (source.removed) {
                // The library no longer has this source. Whatever it was driving has to stop, and the handle is
                // forgotten so nothing tries to resume it.
                bridge.stop(handle);
                source.detach();
                continue;
            }
            AudioSource modern = bridge.engineSource(handle);
            if (modern == null) {
                // The engine no longer has it: another source took its channel, it ended, or it failed. Forgetting
                // the handle keeps the source from being resumed and lets a later play() start it again.
                source.detach();
                continue;
            }
            if (!same(source.sourceVolume, modern.volume())) {
                bridge.setVolume(handle, source.sourceVolume);
            }
            if (!same(source.getPitch(), modern.pitch())) {
                bridge.setPitch(handle, source.getPitch());
            }
            if (!same(source.position.x, modern.position().x())
                    || !same(source.position.y, modern.position().y())
                    || !same(source.position.z, modern.position().z())) {
                bridge.setPosition(handle, source.position.x, source.position.y, source.position.z);
            }
            if (!same(source.velocity.x, modern.velocity().x())
                    || !same(source.velocity.y, modern.velocity().y())
                    || !same(source.velocity.z, modern.velocity().z())) {
                bridge.setVelocity(handle, source.velocity.x, source.velocity.y, source.velocity.z);
            }
            if (source.toLoop != modern.looping()) {
                bridge.setLooping(handle, source.toLoop);
            }
            if (!same(source.priority ? 1.0F : 0.0F, modern.priority())) {
                bridge.setPriority(handle, source.priority);
            }
            if (legacyAttenuation(source.attModel) != modern.attenuation()) {
                bridge.setAttenuation(handle, source.attModel);
            }
            if (!same(source.distOrRoll, modern.rolloff().factor())) {
                bridge.setDistOrRoll(handle, source.distOrRoll);
            }
        }
    }

    private static AttenuationModel legacyAttenuation(int model) {
        return switch (model) {
            case 0 -> AttenuationModel.NONE;
            case 2 -> AttenuationModel.LINEAR;
            default -> AttenuationModel.INVERSE;
        };
    }

    private static boolean same(float a, float b) {
        return Math.abs(a - b) < 0.0001F;
    }
}
