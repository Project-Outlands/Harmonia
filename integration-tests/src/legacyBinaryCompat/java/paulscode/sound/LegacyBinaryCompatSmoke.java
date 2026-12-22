package paulscode.sound;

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

        SoundSystem system = new SoundSystem(paulscode.sound.libraries.LibraryLWJGLOpenAL.class);
        try {
            system.setMasterVolume(0.5F);
            if (system.getMasterVolume() != 0.5F) {
                throw new AssertionError("Master volume mismatch");
            }
            if (command.stringArgs[0].isEmpty() || Math.abs(vector.length() - 1.0F) > 0.0001F) {
                throw new AssertionError("Legacy value type mismatch");
            }
        } finally {
            system.cleanup();
        }
    }
}
