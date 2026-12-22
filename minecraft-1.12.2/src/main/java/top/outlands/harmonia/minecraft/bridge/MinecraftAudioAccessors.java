package top.outlands.harmonia.minecraft.bridge;

import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import paulscode.sound.SoundSystem;
import top.outlands.harmonia.api.AudioEngine;

import java.lang.reflect.Field;

public final class MinecraftAudioAccessors {
    private MinecraftAudioAccessors() {
    }

    public static AudioEngine getAudioEngine(SoundManager manager) {
        Object system = getField(manager, "sndSystem");
        return system instanceof SoundSystem soundSystem ? soundSystem.getAudioEngine() : null;
    }

    public static boolean isAudioLoaded(SoundManager manager) {
        Object loaded = getField(manager, "loaded");
        return loaded instanceof Boolean value && value;
    }

    public static SoundManager getSoundManager(SoundHandler handler) {
        Object manager = getField(handler, "sndManager");
        return manager instanceof SoundManager soundManager ? soundManager : null;
    }

    private static Object getField(Object target, String name) {
        if (target == null) {
            return null;
        }
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
