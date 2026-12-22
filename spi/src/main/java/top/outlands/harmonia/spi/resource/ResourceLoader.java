package top.outlands.harmonia.spi.resource;

import top.outlands.harmonia.api.resource.AudioResourceKey;

import java.io.IOException;
import java.io.InputStream;

public interface ResourceLoader {
    InputStream open(AudioResourceKey key) throws IOException;
}
