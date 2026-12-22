package top.outlands.harmonia.minecraft.sound;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.Sound;
import net.minecraft.util.ResourceLocation;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.audio.AudioVelocity;
import top.outlands.harmonia.api.audio.RolloffModel;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.stream.StreamingPolicy;

public final class MinecraftSoundMapper {
    private MinecraftSoundMapper() {
    }

    public static PlaybackRequest toPlaybackRequest(
            ISound sound,
            float volume,
            float pitch,
            float distOrRoll
    ) {
        Sound entry = sound.func_184364_b();
        ResourceLocation location = entry.func_188721_b();
        return new PlaybackRequest(
                toResourceKey(location),
                null,
                entry.func_188723_h(),
                sound.func_147657_c(),
                volume,
                pitch,
                new AudioPosition(
                        sound.func_147649_g(),
                        sound.func_147654_h(),
                        sound.func_147651_i()
                ),
                AudioVelocity.ZERO,
                toAttenuation(sound.func_147656_j()),
                new RolloffModel(distOrRoll),
                0.0F,
                sound.func_184365_d().func_187948_a(),
                false,
                StreamingPolicy.DROP_OLDEST
        );
    }

    public static AudioResourceKey toResourceKey(ResourceLocation location) {
        return AudioResourceKey.of(location.func_110624_b(), location.func_110623_a());
    }

    private static AttenuationModel toAttenuation(ISound.AttenuationType type) {
        return type == ISound.AttenuationType.LINEAR
                ? AttenuationModel.LINEAR
                : AttenuationModel.NONE;
    }
}
