import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        Runnable myThread = new MyThread();
        Thread thread = new Thread(myThread);
        thread.start();

        Thread anotherThread = new Thread(() -> {
            System.out.println("Hello from another thread!");
        });
        anotherThread.start();

        Runnable runnable = () -> {
            for(int i = 1; i <= 5; i++) {
                System.out.println("Thread:" + Thread.currentThread().getName() + " i:" + i);
                try {
                    Thread.sleep(1000);
                }
                catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        };

        Thread t1 = new Thread(runnable);
        Thread t2 = new Thread(runnable);
        Thread t3 = new Thread(runnable);
        t1.start();
        t2.start();
        t3.start();

        t1.join();
        t2.join();
        t3.join();
        System.out.println("Gata");

        Counter counter = new Counter();
        Runnable increment = () -> {
            for(int i = 1; i <= 100_000; i++) {
                counter.increment();
            }
        };

        Thread t4 = new Thread(increment);
        Thread t5 = new Thread(increment);
        t4.start();
        t5.start();
        t4.join();
        t5.join();
        System.out.println("Counter: " + counter.getCount());

        ExecutorService pool = Executors.newFixedThreadPool(2);
        for(int i = 1; i <= 5; i++) {
            pool.submit(new Task(i));
        }

        CompletableFuture<Integer> rezultat = CompletableFuture.supplyAsync(() -> {
            try {
                Thread.sleep(2000);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            return 21;
        }, pool);

        CompletableFuture<Void> afisare = rezultat.thenApply(x -> 2*x).thenAccept(System.out::println);

        CompletableFuture<Void> fail = CompletableFuture.supplyAsync(() -> {
            try {
                Thread.sleep(2000);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            if(true) {
                throw new IllegalStateException("Server is broken");
            }
            return null;
        }, pool).thenAccept(System.out::println)
                .exceptionally(e -> {
                    System.out.println("Error " + e.getCause().getMessage());
                    return null;
                });

        System.out.println("Astept rezultatul ...");

        pool.shutdown();
    }
}
