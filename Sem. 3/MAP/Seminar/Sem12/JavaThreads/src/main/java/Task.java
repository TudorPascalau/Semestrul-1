import java.util.concurrent.ThreadLocalRandom;

public class Task implements Runnable {
    private final int id;

    public Task(int id) {
        this.id = id;
    }

    @Override
    public void run() {
        String threadName = Thread.currentThread().getName();
        System.out.println("Task" + id + " is running on " + threadName);

        int seconds = ThreadLocalRandom.current().nextInt(1, 4);

        try {
            Thread.sleep(seconds * 1000L);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

    }
}
