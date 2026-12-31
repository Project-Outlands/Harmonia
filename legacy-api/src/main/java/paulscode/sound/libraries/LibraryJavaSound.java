package paulscode.sound.libraries;

import paulscode.sound.Channel;
import paulscode.sound.FilenameURL;
import paulscode.sound.Library;
import paulscode.sound.SoundBuffer;
import paulscode.sound.SoundSystemException;
import paulscode.sound.Source;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.Mixer;
import java.util.HashMap;

/**
 * Compatibility façade for the original Java Sound library. See {@link LibraryFacade}.
 */
public class LibraryJavaSound extends Library {
    public LibraryJavaSound() throws SoundSystemException {
        super();
    }

    @Override
    public void init() throws SoundSystemException {
        throw LibraryFacade.unsupported("LibraryJavaSound", "init");
    }

    public static boolean libraryCompatible() {
        return true;
    }

    @Override
    protected Channel createChannel(int type) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "createChannel");
    }

    @Override
    public void cleanup() {
        throw LibraryFacade.unsupported("LibraryJavaSound", "cleanup");
    }

    @Override
    public boolean loadSound(FilenameURL filename) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "loadSound");
    }

    @Override
    public boolean loadSound(SoundBuffer buffer, String filename) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "loadSound");
    }

    @Override
    public void setMasterVolume(float volume) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "setMasterVolume");
    }

    @Override
    public void newSource(boolean priority, boolean toStream, boolean toLoop, String sourcename,
                          FilenameURL filenameURL, float x, float y, float z, int attModel,
                          float distOrRoll) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "newSource");
    }

    @Override
    public void rawDataStream(AudioFormat format, boolean priority, String sourcename,
                              float x, float y, float z, int attModel, float distOrRoll) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "rawDataStream");
    }

    @Override
    public void quickPlay(boolean priority, boolean toStream, boolean toLoop, String sourcename,
                          FilenameURL filenameURL, float x, float y, float z, int attModel,
                          float distOrRoll, boolean temporary) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "quickPlay");
    }

    @Override
    public void copySources(HashMap<String, Source> sources) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "copySources");
    }

    @Override
    public void setListenerVelocity(float x, float y, float z) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "setListenerVelocity");
    }

    @Override
    public void dopplerChanged() {
        throw LibraryFacade.unsupported("LibraryJavaSound", "dopplerChanged");
    }

    public static Mixer getMixer() {
        throw LibraryFacade.unsupported("LibraryJavaSound", "getMixer");
    }

    public static void setMixer(Mixer mixer) throws SoundSystemException {
        throw LibraryFacade.unsupported("LibraryJavaSound", "setMixer");
    }

    public static MixerRanking getMixerRanking() {
        throw LibraryFacade.unsupported("LibraryJavaSound", "getMixerRanking");
    }

    public static void setMinSampleRate(int sampleRate) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "setMinSampleRate");
    }

    public static void setMaxSampleRate(int sampleRate) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "setMaxSampleRate");
    }

    public static void setLineCount(int lines) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "setLineCount");
    }

    public static void useGainControl(boolean use) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "useGainControl");
    }

    public static void usePanControl(boolean use) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "usePanControl");
    }

    public static void useSampleRateControl(boolean use) {
        throw LibraryFacade.unsupported("LibraryJavaSound", "useSampleRateControl");
    }

    public static String getTitle() {
        return "Java Sound";
    }

    public static String getDescription() {
        return "Compatibility façade (unsupported)";
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    public static class Exception extends SoundSystemException {
        public static final int MIXER_PROBLEM = 101;
        public static MixerRanking mixerRanking;

        public Exception(String message) {
            super(message);
        }

        public Exception(String message, int type) {
            super(message, type);
        }

        public Exception(String message, MixerRanking mixerRanking) {
            super(message);
            Exception.mixerRanking = mixerRanking;
        }
    }

    public static class MixerRanking {
        public static final int HIGH = 1;
        public static final int MEDIUM = 2;
        public static final int LOW = 3;
        public static final int NONE = 4;
        public static int MIXER_EXISTS_PRIORITY;
        public static int MIN_SAMPLE_RATE_PRIORITY;
        public static int MAX_SAMPLE_RATE_PRIORITY;
        public static int LINE_COUNT_PRIORITY;
        public static int GAIN_CONTROL_PRIORITY;
        public static int PAN_CONTROL_PRIORITY;
        public static int SAMPLE_RATE_CONTROL_PRIORITY;
        public Mixer.Info mixerInfo;
        public int rank;
        public boolean mixerExists;
        public boolean minSampleRateOK;
        public boolean maxSampleRateOK;
        public boolean lineCountOK;
        public boolean gainControlOK;
        public boolean panControlOK;
        public boolean sampleRateControlOK;
        public int minSampleRatePossible;
        public int maxSampleRatePossible;
        public int maxLinesPossible;

        public MixerRanking() {
        }

        public MixerRanking(Mixer.Info mixerInfo, int rank, boolean mixerExists,
                            boolean minSampleRateOK, boolean maxSampleRateOK, boolean lineCountOK,
                            boolean gainControlOK, boolean panControlOK,
                            boolean sampleRateControlOK) {
            this.mixerInfo = mixerInfo;
            this.rank = rank;
            this.mixerExists = mixerExists;
            this.minSampleRateOK = minSampleRateOK;
            this.maxSampleRateOK = maxSampleRateOK;
            this.lineCountOK = lineCountOK;
            this.gainControlOK = gainControlOK;
            this.panControlOK = panControlOK;
            this.sampleRateControlOK = sampleRateControlOK;
        }

        public void rank(Mixer.Info mixerInfo) throws Exception {
            throw LibraryFacade.unsupported("LibraryJavaSound.MixerRanking", "rank");
        }
    }
}
