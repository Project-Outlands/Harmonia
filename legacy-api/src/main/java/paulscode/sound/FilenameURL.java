package paulscode.sound;

import java.net.URL;

public class FilenameURL {
    private String filename;
    private URL url;

    public FilenameURL(URL url, String identifier) {
        this.url = url;
        this.filename = identifier;
    }

    public FilenameURL(String filename) {
        this.filename = filename;
    }

    public String getFilename() {
        return filename;
    }

    public URL getURL() {
        if (url == null && filename != null) {
            if (filename.matches(SoundSystemConfig.PREFIX_URL)) {
                try {
                    url = new URL(filename);
                } catch (Exception e) {
                    SoundSystemConfig.getLogger().errorMessage("FilenameURL", "Unable to open URL " + filename, 0);
                }
            } else {
                url = getClass().getClassLoader().getResource(SoundSystemConfig.getSoundFilesPackage() + filename);
            }
        }
        return url;
    }
}
