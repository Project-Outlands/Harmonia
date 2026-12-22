package top.outlands.harmonia.spi.backend;

public record BackendCapabilities(
        boolean streaming,
        boolean efx,
        boolean deviceEnumeration,
        boolean contextRecreation,
        int maxBuffers,
        int maxSources
) {
}
