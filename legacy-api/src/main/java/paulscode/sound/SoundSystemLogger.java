package paulscode.sound;

public class SoundSystemLogger {
    public void message(String message, int indent) {
        print(indent, "[INFO] " + message);
    }

    public void importantMessage(String message, int indent) {
        print(indent, "[IMPORTANT] " + message);
    }

    public boolean errorCheck(boolean error, String className, String method, int indent) {
        if (error) {
            errorMessage(className, method + " failed", indent);
        }
        return error;
    }

    public void errorMessage(String className, String message, int indent) {
        print(indent, "[ERROR] " + className + ": " + message);
    }

    public void printStackTrace(Exception exception, int indent) {
        print(indent, exception.toString());
        for (StackTraceElement element : exception.getStackTrace()) {
            print(indent + 1, "at " + element);
        }
    }

    public void printExceptionMessage(Exception exception, int indent) {
        print(indent, exception.getMessage());
    }

    private static void print(int indent, String message) {
        System.out.println(" ".repeat(Math.max(0, indent * 2)) + message);
    }
}
