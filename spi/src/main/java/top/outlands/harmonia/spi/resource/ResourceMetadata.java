package top.outlands.harmonia.spi.resource;

import top.outlands.harmonia.api.resource.AudioResourceKey;

public record ResourceMetadata(AudioResourceKey key, long sizeBytes, String contentType) {
}
