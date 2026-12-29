package top.outlands.harmonia.minecraft.sound;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.Sound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.audio.AudioVelocity;
import top.outlands.harmonia.api.audio.RolloffModel;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.stream.StreamingPolicy;
import top.outlands.harmonia.minecraft.util.MinecraftReflection;

public final class MinecraftSoundMapper {
    private MinecraftSoundMapper() {
    }

    public static PlaybackRequest toPlaybackRequest(
            ISound sound,
            float volume,
            float pitch,
            float distOrRoll
    ) {
        Sound entry = MinecraftReflection.invoke(
                sound,
                ISound.class,
                "func_184364_b",
                "getSound",
                new Class<?>[0]
        );
        ResourceLocation location = MinecraftReflection.invoke(
                entry,
                Sound.class,
                "func_188721_b",
                "getSoundAsOggLocation",
                new Class<?>[0]
        );
        boolean streaming = MinecraftReflection.invoke(
                entry,
                Sound.class,
                "func_188723_h",
                "isStreaming",
                new Class<?>[0]
        );
        boolean looping = MinecraftReflection.invoke(
                sound,
                ISound.class,
                "func_147657_c",
                "canRepeat",
                new Class<?>[0]
        );
        float x = MinecraftReflection.invoke(sound, ISound.class, "func_147649_g", "getXPosF", new Class<?>[0]);
        float y = MinecraftReflection.invoke(sound, ISound.class, "func_147654_h", "getYPosF", new Class<?>[0]);
        float z = MinecraftReflection.invoke(sound, ISound.class, "func_147651_i", "getZPosF", new Class<?>[0]);
        ISound.AttenuationType attenuationType = MinecraftReflection.invoke(
                sound,
                ISound.class,
                "func_147656_j",
                "getAttenuationType",
                new Class<?>[0]
        );
        SoundCategory category = MinecraftReflection.invoke(
                sound,
                ISound.class,
                "func_184365_d",
                "getCategory",
                new Class<?>[0]
        );
        String categoryName = MinecraftReflection.invoke(
                category,
                SoundCategory.class,
                "func_187948_a",
                "getName",
                new Class<?>[0]
        );
        return new PlaybackRequest(
                toResourceKey(location),
                null,
                streaming,
                looping,
                volume,
                pitch,
                new AudioPosition(x, y, z),
                AudioVelocity.ZERO,
                toAttenuation(attenuationType),
                new RolloffModel(distOrRoll),
                0.0F,
                categoryName,
                false,
                StreamingPolicy.DROP_OLDEST
        );
    }

    public static AudioResourceKey toResourceKey(ResourceLocation location) {
        String namespace = MinecraftReflection.invoke(
                location,
                ResourceLocation.class,
                "func_110624_b",
                "getNamespace",
                new Class<?>[0]
        );
        String path = MinecraftReflection.invoke(
                location,
                ResourceLocation.class,
                "func_110623_a",
                "getPath",
                new Class<?>[0]
        );
        return AudioResourceKey.of(namespace, path);
    }

    private static AttenuationModel toAttenuation(ISound.AttenuationType type) {
        return type == ISound.AttenuationType.LINEAR
                ? AttenuationModel.LINEAR
                : AttenuationModel.NONE;
    }
}
