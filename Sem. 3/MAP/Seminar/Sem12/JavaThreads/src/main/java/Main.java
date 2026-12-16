import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) {
        try {
            //ex1();
            //ex2();
            //ex3();
            //ex4();
            ex5(false);
            ex5(true);
        }
        catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    private static void ex1() throws InterruptedException {
        Thread thread = new Thread(() -> System.out.println("Hello from thread"));

        thread.start();
        thread.join();
    }

    private static void ex2() throws InterruptedException {
        Runnable task = () -> {
            try {
                for(int i = 1; i <= 5; i++) {
                    System.out.println(Thread.currentThread().getName() + ": " + i);

                    if(i < 5) {
                        Thread.sleep(1000);
                    }
                }
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        Thread t1 = new Thread(task, "Thread 1");
        Thread t2 = new Thread(task, "Thread 2");
        Thread t3 = new Thread(task, "Thread 3");

        t1.start();
        t2.start();
        t3.start();

        t1.join();
        t2.join();
        t3.join();

        System.out.println("Gata");
    }

    private static void ex3() throws InterruptedException {
        Counter counter = new Counter();

        Runnable task = () -> {
            for (int i = 0; i < 100_000; i++) {
                counter.increment();
            }
        };

        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);

        t1.start();
        t2.start();

        t1.join();
        t2.join();

        System.out.println("Valoarea contorului: " + counter.getCount());
    }

    private static void ex4() {
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            for (int id = 1; id <= 5; id++) {
                pool.submit(new Task(id));
            }
        }
    }

    private static void ex5(boolean simulateError) {
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            CompletableFuture<Integer> rezultat = CompletableFuture.supplyAsync(() -> {
                try {
                    Thread.sleep(2000);
                }
                catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new CompletionException(e);
                }

                if (simulateError) {
                    throw new IllegalStateException("Operation failed.");
                }

                return 21;
            }, pool);

            System.out.println("Waiting result...");

            CompletableFuture<Void> afisare = rezultat
                    .thenApply(valoare -> valoare * 2)
                    .thenAccept(valoare -> System.out.println("Result: " + valoare))
                    .exceptionally(ex -> {
                        System.out.println("Error: " + ex.getCause().getMessage());
                        return null;
                    });

            afisare.join();
        }
    }
}
