package top.outlands.harmonia.spi.backend;

public record BackendStatistics(
        int devicesOpened,
        int contextsCreated,
        int buffersCreated,
        int channelsCreated,
        long bytesUploaded
) {
}
