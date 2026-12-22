package top.outlands.harmonia.legacy;

import paulscode.sound.FilenameURL;

import java.io.IOException;
import java.io.InputStream;

@FunctionalInterface
public interface LegacyResourceResolver {
    InputStream open(FilenameURL filename) throws IOException;
}
