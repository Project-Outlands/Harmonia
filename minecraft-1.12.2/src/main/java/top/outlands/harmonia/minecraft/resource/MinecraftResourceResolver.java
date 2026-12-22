package top.outlands.harmonia.minecraft.resource;

import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.resource.AudioResourceResolver;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

public final class MinecraftResourceResolver implements AudioResourceResolver {
    private final IResourceManager resourceManager;

    public MinecraftResourceResolver(IResourceManager resourceManager) {
        this.resourceManager = Objects.requireNonNull(resourceManager, "resourceManager");
    }

    @Override
    public InputStream resolve(AudioResourceKey key) throws IOException {
        ResourceLocation location = new ResourceLocation(key.namespace(), key.path());
        IResource resource = resourceManager.func_110536_a(location);
        return new ResourceInputStream(resource);
    }

    private static final class ResourceInputStream extends FilterInputStream {
        private final IResource resource;

        private ResourceInputStream(IResource resource) throws IOException {
            super(resource.func_110527_b());
            this.resource = resource;
        }

        @Override
        public void close() throws IOException {
            try {
                super.close();
            } finally {
                resource.close();
            }
        }
    }
}
