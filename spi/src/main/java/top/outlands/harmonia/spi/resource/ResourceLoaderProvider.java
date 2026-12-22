package top.outlands.harmonia.spi.resource;

@FunctionalInterface
public interface ResourceLoaderProvider {
    ResourceLoader create();
}
