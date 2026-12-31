package paulscode.sound;

public class CommandObject {
    public static final int INITIALIZE = 1;
    public static final int LOAD_SOUND = 2;
    public static final int LOAD_DATA = 3;
    public static final int UNLOAD_SOUND = 4;
    public static final int QUEUE_SOUND = 5;
    public static final int DEQUEUE_SOUND = 6;
    public static final int FADE_OUT = 7;
    public static final int FADE_OUT_IN = 8;
    public static final int CHECK_FADE_VOLUMES = 9;
    public static final int NEW_SOURCE = 10;
    public static final int RAW_DATA_STREAM = 11;
    public static final int QUICK_PLAY = 12;
    public static final int SET_POSITION = 13;
    public static final int SET_VOLUME = 14;
    public static final int SET_PITCH = 15;
    public static final int SET_PRIORITY = 16;
    public static final int SET_LOOPING = 17;
    public static final int SET_ATTENUATION = 18;
    public static final int SET_DIST_OR_ROLL = 19;
    public static final int CHANGE_DOPPLER_FACTOR = 20;
    public static final int CHANGE_DOPPLER_VELOCITY = 21;
    public static final int SET_VELOCITY = 22;
    public static final int SET_LISTENER_VELOCITY = 23;
    public static final int PLAY = 24;
    public static final int FEED_RAW_AUDIO_DATA = 25;
    public static final int PAUSE = 26;
    public static final int STOP = 27;
    public static final int REWIND = 28;
    public static final int FLUSH = 29;
    public static final int CULL = 30;
    public static final int ACTIVATE = 31;
    public static final int SET_TEMPORARY = 32;
    public static final int REMOVE_SOURCE = 33;
    public static final int MOVE_LISTENER = 34;
    public static final int SET_LISTENER_POSITION = 35;
    public static final int TURN_LISTENER = 36;
    public static final int SET_LISTENER_ANGLE = 37;
    public static final int SET_LISTENER_ORIENTATION = 38;
    public static final int SET_MASTER_VOLUME = 39;
    public static final int NEW_LIBRARY = 40;

    public byte[] buffer;
    public int[] intArgs;
    public float[] floatArgs;
    public long[] longArgs;
    public boolean[] boolArgs;
    public String[] stringArgs;
    public Class[] classArgs;
    public Object[] objectArgs;
    public int Command;

    public CommandObject(int command) {
        Command = command;
    }

    public CommandObject(int command, int value) {
        this(command);
        intArgs = new int[] {value};
    }

    public CommandObject(int command, Class value) {
        this(command);
        classArgs = new Class[] {value};
    }

    public CommandObject(int command, float value) {
        this(command);
        floatArgs = new float[] {value};
    }

    public CommandObject(int command, String value) {
        this(command);
        stringArgs = new String[] {value};
    }

    public CommandObject(int command, Object value) {
        this(command);
        objectArgs = new Object[] {value};
    }

    public CommandObject(int command, String text, Object value) {
        this(command);
        stringArgs = new String[] {text};
        objectArgs = new Object[] {value};
    }

    public CommandObject(int command, String text, byte[] value) {
        this(command);
        stringArgs = new String[] {text};
        buffer = value;
    }

    public CommandObject(int command, String text, Object value, long time) {
        this(command, text, value);
        longArgs = new long[] {time};
    }

    public CommandObject(int command, String text, Object value, long out, long in) {
        this(command, text, value);
        longArgs = new long[] {out, in};
    }

    public CommandObject(int command, String first, String second) {
        this(command);
        stringArgs = new String[] {first, second};
    }

    public CommandObject(int command, String text, int value) {
        this(command);
        stringArgs = new String[] {text};
        intArgs = new int[] {value};
    }

    public CommandObject(int command, String text, float value) {
        this(command);
        stringArgs = new String[] {text};
        floatArgs = new float[] {value};
    }

    public CommandObject(int command, String text, boolean value) {
        this(command);
        stringArgs = new String[] {text};
        boolArgs = new boolean[] {value};
    }

    public CommandObject(int command, float x, float y, float z) {
        this(command);
        floatArgs = new float[] {x, y, z};
    }

    public CommandObject(int command, String text, float x, float y, float z) {
        this(command);
        stringArgs = new String[] {text};
        floatArgs = new float[] {x, y, z};
    }

    /**
     * Listener orientation: {@code (IFFFFFF)V} is the descriptor the original Paulscode class has, and bytecode
     * compiled against the original jars creates {@code SET_LISTENER_ORIENTATION} commands with it.
     */
    public CommandObject(int command, float x, float y, float z, float upX, float upY, float upZ) {
        this(command);
        floatArgs = new float[] {x, y, z, upX, upY, upZ};
    }

    public CommandObject(int command, boolean priority, boolean toStream, boolean toLoop,
                         String sourcename, Object filenameURL, float x, float y, float z,
                         int attenuation, float distOrRoll) {
        this(command);
        boolArgs = new boolean[] {priority, toStream, toLoop};
        stringArgs = new String[] {sourcename};
        objectArgs = new Object[] {filenameURL};
        floatArgs = new float[] {x, y, z, distOrRoll};
        intArgs = new int[] {attenuation};
    }

    public CommandObject(int command, boolean priority, boolean toStream, boolean toLoop,
                         String sourcename, Object filenameURL, float x, float y, float z,
                         int attenuation, float distOrRoll, boolean temporary) {
        this(command, priority, toStream, toLoop, sourcename, filenameURL, x, y, z, attenuation, distOrRoll);
        boolArgs = new boolean[] {priority, toStream, toLoop, temporary};
    }

    public CommandObject(int command, Object audioFormat, boolean priority, String sourcename,
                         float x, float y, float z, int attenuation, float distOrRoll) {
        this(command);
        objectArgs = new Object[] {audioFormat};
        boolArgs = new boolean[] {priority};
        stringArgs = new String[] {sourcename};
        floatArgs = new float[] {x, y, z, distOrRoll};
        intArgs = new int[] {attenuation};
    }
}
