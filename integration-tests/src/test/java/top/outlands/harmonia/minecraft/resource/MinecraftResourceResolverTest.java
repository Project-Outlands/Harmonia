package top.outlands.harmonia.minecraft.resource;

import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;
import top.outlands.harmonia.api.resource.AudioResourceKey;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class MinecraftResourceResolverTest {
    @Test
    void resolvesAndClosesMinecraftResource() throws Exception {
        byte[] data = new byte[] {1, 2, 3, 4};
        AtomicBoolean closed = new AtomicBoolean();
        IResource resource = (IResource) Proxy.newProxyInstance(
                IResource.class.getClassLoader(),
                new Class<?>[] {IResource.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "func_110527_b" -> new ByteArrayInputStream(data);
                    case "close" -> {
                        closed.set(true);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
        IResourceManager manager = (IResourceManager) Proxy.newProxyInstance(
                IResourceManager.class.getClassLoader(),
                new Class<?>[] {IResourceManager.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("func_110536_a")) {
                        ResourceLocation location = (ResourceLocation) args[0];
                        assertEquals("sounds/tone.ogg", location.func_110623_a());
                        assertEquals("test", location.func_110624_b());
                        return resource;
                    }
                    throw new UnsupportedOperationException(method.getName());
                }
        );

        var resolver = new MinecraftResourceResolver(manager);
        try (InputStream input = resolver.resolve(AudioResourceKey.of("test", "sounds/tone.ogg"))) {
            assertArrayEquals(data, input.readAllBytes());
        }
        assertTrue(closed.get());
    }
}
