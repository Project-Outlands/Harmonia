package top.outlands.harmonia.api.resource;

import java.io.IOException;
import java.io.InputStream;

@FunctionalInterface
public interface AudioResourceResolver {
    InputStream resolve(AudioResourceKey key) throws IOException;
}
