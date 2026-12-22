package top.outlands.harmonia.legacy;

import paulscode.sound.Source;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.audio.AudioSource;
import top.outlands.harmonia.api.audio.AudioVelocity;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.RolloffModel;

import java.util.Map;

public final class LegacySourceBinding {
    private LegacySourceBinding() {
    }

    public static void sync(Map<String, Source> sources, LegacyAudioBridge bridge) {
        for (Source source : sources.values()) {
            if (source.playbackHandle() == null) {
                continue;
            }
            if (source.removed) {
                bridge.stop(source.playbackHandle());
                continue;
            }
            AudioSource modern = bridge.engineSource(source.playbackHandle());
            if (modern == null) {
                continue;
            }
            if (!same(source.sourceVolume, modern.volume())) {
                bridge.setVolume(source.playbackHandle(), source.sourceVolume);
            }
            if (!same(source.getPitch(), modern.pitch())) {
                bridge.setPitch(source.playbackHandle(), source.getPitch());
            }
            if (!same(source.position.x, modern.position().x())
                    || !same(source.position.y, modern.position().y())
                    || !same(source.position.z, modern.position().z())) {
                bridge.setPosition(source.playbackHandle(), source.position.x, source.position.y, source.position.z);
            }
            if (!same(source.velocity.x, modern.velocity().x())
                    || !same(source.velocity.y, modern.velocity().y())
                    || !same(source.velocity.z, modern.velocity().z())) {
                bridge.setVelocity(source.playbackHandle(), source.velocity.x, source.velocity.y, source.velocity.z);
            }
            if (source.toLoop != modern.looping()) {
                bridge.setLooping(source.playbackHandle(), source.toLoop);
            }
            if (legacyAttenuation(source.attModel) != modern.attenuation()) {
                bridge.setAttenuation(source.playbackHandle(), source.attModel);
            }
            if (!same(source.distOrRoll, modern.rolloff().factor())) {
                bridge.setDistOrRoll(source.playbackHandle(), source.distOrRoll);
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
