package top.outlands.harmonia.minecraft.resource;

import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.resource.AudioResourceResolver;
import top.outlands.harmonia.minecraft.util.MinecraftReflection;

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
        IResource resource = getResource(resourceManager, location);
        return new ResourceInputStream(resource);
    }

    private static IResource getResource(IResourceManager resourceManager, ResourceLocation location) throws IOException {
        try {
            return MinecraftReflection.invoke(
                    resourceManager,
                    IResourceManager.class,
                    "func_110536_a",
                    "getResource",
                    new Class<?>[]{ResourceLocation.class},
                    location
            );
        } catch (IllegalStateException e) {
            if (e.getCause() instanceof IOException ioException) {
                throw ioException;
            }
            throw e;
        }
    }

    private static InputStream getInputStream(IResource resource) {
        try {
            return MinecraftReflection.invoke(
                    resource,
                    IResource.class,
                    "func_110527_b",
                    "getInputStream",
                    new Class<?>[0]
            );
        } catch (IllegalStateException e) {
            if (e.getCause() instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw e;
        }
    }

    private static final class ResourceInputStream extends FilterInputStream {
        private final IResource resource;

        private ResourceInputStream(IResource resource) throws IOException {
            super(getInputStream(resource));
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
