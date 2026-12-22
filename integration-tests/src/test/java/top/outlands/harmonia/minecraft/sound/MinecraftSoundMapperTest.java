package top.outlands.harmonia.minecraft.sound;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.Sound;
import net.minecraft.client.audio.SoundEventAccessor;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.audio.AttenuationModel;
import top.outlands.harmonia.api.audio.AudioPosition;
import top.outlands.harmonia.api.playback.PlaybackRequest;
import top.outlands.harmonia.api.resource.AudioResourceKey;

import static org.junit.jupiter.api.Assertions.*;

class MinecraftSoundMapperTest {
    @Test
    void mapsVanillaSoundToModernPlaybackRequest() {
        Sound entry = new Sound("test:tone", 1.0F, 1.0F, 1, Sound.Type.FILE, false);
        ISound sound = new TestSound(entry);

        PlaybackRequest request = MinecraftSoundMapper.toPlaybackRequest(sound, 0.7F, 1.2F, 0.03F);

        assertEquals(AudioResourceKey.of("test", "sounds/tone.ogg"), request.resourceKey());
        assertFalse(request.streaming());
        assertFalse(request.looping());
        assertEquals(0.7F, request.volume());
        assertEquals(1.2F, request.pitch());
        assertEquals(new AudioPosition(1.0F, 2.0F, 3.0F), request.position());
        assertEquals(AttenuationModel.LINEAR, request.attenuation());
        assertEquals("music", request.category());
    }

    private static final class TestSound implements ISound {
        private final Sound sound;

        private TestSound(Sound sound) {
            this.sound = sound;
        }

        @Override
        public ResourceLocation func_147650_b() {
            return sound.func_188719_a();
        }

        @Override
        public SoundEventAccessor func_184366_a(SoundHandler handler) {
            return null;
        }

        @Override
        public Sound func_184364_b() {
            return sound;
        }

        @Override
        public SoundCategory func_184365_d() {
            return SoundCategory.MUSIC;
        }

        @Override
        public boolean func_147657_c() {
            return false;
        }

        @Override
        public int func_147652_d() {
            return 0;
        }

        @Override
        public float func_147653_e() {
            return 1.0F;
        }

        @Override
        public float func_147655_f() {
            return 1.0F;
        }

        @Override
        public float func_147649_g() {
            return 1.0F;
        }

        @Override
        public float func_147654_h() {
            return 2.0F;
        }

        @Override
        public float func_147651_i() {
            return 3.0F;
        }

        @Override
        public AttenuationType func_147656_j() {
            return AttenuationType.LINEAR;
        }
    }
}
