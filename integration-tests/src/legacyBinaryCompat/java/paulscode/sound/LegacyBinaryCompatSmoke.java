package paulscode.sound;

import java.util.List;

/**
 * Compiled against the original Paulscode jars and run on the Harmonia compatibility runtime, so that a descriptor
 * Harmonia no longer has shows up as a linkage error exactly as it would for a mod built against those jars.
 */
public final class LegacyBinaryCompatSmoke {
    public static void main(String[] args) throws Exception {
        SoundSystemConfig.setNumberNormalChannels(32);
        CommandObject command = new CommandObject(
                CommandObject.NEW_SOURCE,
                true,
                false,
                false,
                "binary-source",
                new FilenameURL("binary-source.wav"),
                0.0F,
                0.0F,
                0.0F,
                SoundSystemConfig.ATTENUATION_NONE,
                0.03F
        );
        Vector3D vector = new Vector3D(1.0F, 2.0F, 3.0F);
        vector.normalize();
        CommandObject orientation = new CommandObject(
                CommandObject.SET_LISTENER_ORIENTATION,
                0.0F,
                0.0F,
                -1.0F,
                0.0F,
                1.0F,
                0.0F
        );

        SoundSystem system = new SoundSystem(paulscode.sound.libraries.LibraryLWJGLOpenAL.class);
        try {
            system.setMasterVolume(0.5F);
            if (system.getMasterVolume() != 0.5F) {
                throw new AssertionError("Master volume mismatch");
            }
            if (command.stringArgs[0].isEmpty() || Math.abs(vector.length() - 1.0F) > 0.0001F) {
                throw new AssertionError("Legacy value type mismatch");
            }

            if (!system.CommandQueue(orientation)) {
                throw new AssertionError("SET_LISTENER_ORIENTATION was not handled");
            }
            if (system.getListenerData().lookAt.z != -1.0F) {
                throw new AssertionError("Listener orientation was not applied");
            }

            List<CommandObject> commandQueue = system.commandQueue;
            List<Channel> normalChannels = system.soundLibrary.normalChannels;
            List<Channel> streamingChannels = system.soundLibrary.streamingChannels;
            if (commandQueue == null || normalChannels == null || streamingChannels == null) {
                throw new AssertionError("Protected legacy fields are missing");
            }
        } finally {
            system.cleanup();
        }
    }
}
