package paulscode.sound;

public class CommandThread extends SimpleThread {
    protected SoundSystemLogger logger;
    protected String className;

    public CommandThread(SoundSystem soundSystem) {
        logger = SoundSystemConfig.getLogger();
        className = getClass().getName();
    }

    @Override
    protected void cleanup() {
        super.cleanup();
    }

    @Override
    public void run() {
    }

    protected void message(String message, int indent) {
        logger.message(message, indent);
    }

    protected void importantMessage(String message, int indent) {
        logger.importantMessage(message, indent);
    }

    protected boolean errorCheck(boolean error, String message) {
        return logger.errorCheck(error, className, message, 0);
    }

    protected void errorMessage(String message, int indent) {
        logger.errorMessage(className, message, indent);
    }
}
