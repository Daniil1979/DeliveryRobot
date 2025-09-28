import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {

    public static final Map<Integer, Integer> sizeToFreq = new HashMap<>();
    private static final Object lock = new Object();
    private static volatile Integer lastLeaderKey = null;

    public static String generateRoute(String letters, int length) {
        Random random = new Random();
        StringBuilder route = new StringBuilder();
        for (int i = 0; i < length; i++) {
            route.append(letters.charAt(random.nextInt(letters.length())));
        }
        return route.toString();
    }

    public static void main(String[] args) throws InterruptedException {
        int totalThreads = 1000;

        Thread loggerThread = new Thread(() -> {
            while (!Thread.interrupted()) {
                synchronized (lock) {
                    try {
                        lock.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }

                Map.Entry<Integer, Integer> maxEntry;
                synchronized (sizeToFreq) {
                    maxEntry = null;
                    for (Map.Entry<Integer, Integer> entry : sizeToFreq.entrySet()) {
                        if (maxEntry == null || entry.getValue() > maxEntry.getValue()) {
                            maxEntry = entry;
                        }
                    }
                }

                if (maxEntry != null) {
                    Integer currentKey = maxEntry.getKey();
                    if (!currentKey.equals(lastLeaderKey)) {
                        System.out.println("Новый лидер: " + currentKey +
                                " (встретился " + maxEntry.getValue() + " раз)");
                        lastLeaderKey = currentKey;
                    }
                }
            }
        });

        loggerThread.start();

        ExecutorService executor = Executors.newFixedThreadPool(totalThreads);

        for (int i = 0; i < totalThreads; i++) {
            executor.submit(() -> {
                String route = generateRoute("RLRFR", 100);
                int countR = (int) route.chars().filter(ch -> ch == 'R').count();

                synchronized (sizeToFreq) {
                    sizeToFreq.put(countR, sizeToFreq.getOrDefault(countR, 0) + 1);
                }

                synchronized (lock) {
                    lock.notify();
                }
            });
        }

        executor.shutdown();
        boolean finished = executor.awaitTermination(10, TimeUnit.SECONDS);
        if (!finished) {
            executor.shutdownNow();
        }

        loggerThread.interrupt();
        loggerThread.join(1000);

        Map.Entry<Integer, Integer> mostFrequent;
        synchronized (sizeToFreq) {
            mostFrequent = null;
            for (Map.Entry<Integer, Integer> entry : sizeToFreq.entrySet()) {
                if (mostFrequent == null || entry.getValue() > mostFrequent.getValue()) {
                    mostFrequent = entry;
                }
            }
        }

        if (mostFrequent != null) {
            System.out.println("Самое частое количество повторений " + mostFrequent.getKey() +
                    " (встретилось " + mostFrequent.getValue() + " раз)");
            System.out.println("Другие размеры:");
            synchronized (sizeToFreq) {
                for (Map.Entry<Integer, Integer> entry : sizeToFreq.entrySet()) {
                    if (!entry.equals(mostFrequent)) {
                        System.out.println("- " + entry.getKey() + " (" + entry.getValue() + " раз)");
                    }
                }
            }
        }
    }
}