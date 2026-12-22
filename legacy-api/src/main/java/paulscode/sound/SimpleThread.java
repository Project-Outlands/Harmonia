package paulscode.sound;

public class SimpleThread extends Thread {
    private boolean dying;
    private boolean sleeping;

    public SimpleThread() {
        setDaemon(true);
    }

    protected void cleanup() {
        dying = true;
    }

    @Override
    public void run() {
    }

    public void restart() {
        if (isAlive()) {
            return;
        }
        dying = false;
        start();
    }

    public boolean alive() {
        return isAlive();
    }

    public void kill() {
        dying = true;
        interrupt();
    }

    protected boolean dying() {
        return dying;
    }

    protected void snooze(long milliseconds) {
        sleeping = true;
        try {
            sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            sleeping = false;
        }
    }

    protected boolean sleeping() {
        return sleeping;
    }
}
