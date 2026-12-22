package top.outlands.harmonia.api;

public record AudioEngineInfo(String name, String version, String backendName) {
    public AudioEngineInfo {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("version must not be blank");
        }
        if (backendName == null || backendName.isBlank()) {
            throw new IllegalArgumentException("backendName must not be blank");
        }
    }
}
