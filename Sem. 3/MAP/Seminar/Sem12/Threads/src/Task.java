import java.util.concurrent.ThreadLocalRandom;

public class Task implements Runnable {

    private int id;

    public Task(int id) {
        this.id = id;
    }

    @Override
    public void run() {
        int seconds = ThreadLocalRandom.current().nextInt(1, 4);
        System.out.println("Task " + id + " on "+ Thread.currentThread().getName() + ":" + seconds + "s");
        try {
            Thread.sleep(seconds * 1000L);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
