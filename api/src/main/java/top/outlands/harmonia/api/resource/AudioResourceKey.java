package top.outlands.harmonia.api.resource;

public record AudioResourceKey(String namespace, String path) {
    public AudioResourceKey {
        if (namespace == null || namespace.isBlank()) {
            throw new IllegalArgumentException("namespace must not be blank");
        }
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("path must not be blank");
        }
    }

    public static AudioResourceKey of(String namespace, String path) {
        return new AudioResourceKey(namespace, path);
    }

    public static AudioResourceKey minecraft(String path) {
        return of("minecraft", path);
    }
}
