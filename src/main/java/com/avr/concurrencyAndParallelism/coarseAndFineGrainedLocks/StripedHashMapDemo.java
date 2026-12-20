package com.avr.concurrencyAndParallelism.coarseAndFineGrainedLocks;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class StripedHashMapDemo {

    // Coarse-grained lock HashMap for comparison
    static class CoarseHashMap {
        private final Map<Integer, Integer> map = new HashMap<>();
        private final Object lock = new Object();

        public int get(Integer key) {
            synchronized (lock) {
                return map.get(key);
            }
        }

        public void put(Integer key, Integer value) {
            synchronized (lock) {
                map.put(key, value);
            }
        }

        public void remove(Integer key) {
            synchronized (lock) {
                map.remove(key);
            }
        }

        public int size() {
            synchronized (lock) {
                return map.size();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== StripedHashMap Multi-threading Demo ===\n");

        // Demo 1: Basic functionality
        demoBasicFunctionality();

        // Demo 2: Concurrent access demonstration
        demoConcurrentAccess();

        // Demo 3: Performance comparison
        demoPerformanceComparison();

        // Demo 4: Stripe distribution visualization
        demoStripeDistribution();
    }

    private static void demoBasicFunctionality() {
        System.out.println("--- Demo 1: Basic Functionality ---");
        StripedHashMap map = new StripedHashMap();

        map.put(1, 100);
        map.put(2, 200);
        map.put(3, 300);

        System.out.println("Put: (1,100), (2,200), (3,300)");
        System.out.println("Get(1): " + map.get(1));
        System.out.println("Get(2): " + map.get(2));
        System.out.println("Get(3): " + map.get(3));
        System.out.println("Get(999) (non-existent): " + map.get(999));
        System.out.println("Size: " + map.size());

        map.remove(2);
        System.out.println("After remove(2):");
        System.out.println("Get(2): " + map.get(2));
        System.out.println("Size: " + map.size());

        map.put(1, 999); // Overwrite
        System.out.println("After put(1, 999) (overwrite):");
        System.out.println("Get(1): " + map.get(1));
        System.out.println("Size: " + map.size());
        System.out.println();
    }

    private static void demoConcurrentAccess() throws InterruptedException {
        System.out.println("--- Demo 2: Concurrent Access ---");
        StripedHashMap map = new StripedHashMap();

        int numThreads = 8;
        int operationsPerThread = 5000;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numThreads);
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);

        AtomicLong totalOperations = new AtomicLong(0);
        AtomicLong successfulGets = new AtomicLong(0);

        System.out.println("Starting " + numThreads + " threads, each performing " + operationsPerThread + " operations...");

        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            executor.submit(() -> {
                try {
                    startLatch.await();

                    Random random = new Random(threadId);
                    for (int i = 0; i < operationsPerThread; i++) {
                        int key = random.nextInt(1000);
                        int opType = random.nextInt(3);

                        switch (opType) {
                            case 0:
                                map.put(key, key * 10);
                                break;
                            case 1:
                                Integer val = map.get(key);
                                if (val != null) successfulGets.incrementAndGet();
                                break;
                            case 2:
                                map.remove(key);
                                break;
                        }
                        totalOperations.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        long startTime = System.nanoTime();
        startLatch.countDown();
        endLatch.await();
        long endTime = System.nanoTime();

        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        double durationMs = (endTime - startTime) / 1_000_000.0;
        System.out.println("Completed in " + String.format("%.2f", durationMs) + " ms");
        System.out.println("Total operations: " + totalOperations.get());
        System.out.println("Successful gets: " + successfulGets.get());
        System.out.println("Final map size: " + map.size());
        System.out.println("Throughput: " + String.format("%.0f", totalOperations.get() / (durationMs / 1000)) + " ops/sec");
        System.out.println();
    }

    private static void demoPerformanceComparison() throws InterruptedException {
        System.out.println("--- Demo 3: Performance Comparison (Striped vs Coarse-grained) ---");

        int numThreads = 16;
        int operationsPerThread = 10000;
        int keyRange = 10000;

        // Warm up
        runBenchmark(new StripedHashMapAdapter(), numThreads, 1000, keyRange);
        runBenchmark(new CoarseHashMapAdapter(), numThreads, 1000, keyRange);

        System.out.println("Running benchmarks...");

        // StripedHashMap benchmark
        BenchmarkResult stripedResult = runBenchmark(new StripedHashMapAdapter(), numThreads, operationsPerThread, keyRange);

        // CoarseHashMap benchmark
        BenchmarkResult coarseResult = runBenchmark(new CoarseHashMapAdapter(), numThreads, operationsPerThread, keyRange);

        System.out.println("\nResults:");
        System.out.println("StripedHashMap:  " + String.format("%.2f", stripedResult.durationMs) + " ms, "
                + String.format("%.0f", stripedResult.throughput) + " ops/sec");
        System.out.println("CoarseHashMap:   " + String.format("%.2f", coarseResult.durationMs) + " ms, "
                + String.format("%.0f", coarseResult.throughput) + " ops/sec");

        double speedup = coarseResult.durationMs / stripedResult.durationMs;
        System.out.println("\nSpeedup (Striped vs Coarse): " + String.format("%.2fx", speedup));

        if (speedup > 1.0) {
            System.out.println("StripedHashMap is " + String.format("%.1f%%", (speedup - 1) * 100) + " faster!");
        } else {
            System.out.println("CoarseHashMap performed better in this scenario (low contention or small key range).");
        }
        System.out.println();
    }

    private static BenchmarkResult runBenchmark(MapOperations map, int numThreads, int operationsPerThread, int keyRange)
            throws InterruptedException {
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numThreads);
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);

        AtomicLong totalOps = new AtomicLong(0);

        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    Random random = new Random(threadId + System.nanoTime());

                    for (int i = 0; i < operationsPerThread; i++) {
                        int key = random.nextInt(keyRange);
                        int opType = random.nextInt(3);

                        switch (opType) {
                            case 0: map.put(key, key * 10); break;
                            case 1: map.get(key); break;
                            case 2: map.remove(key); break;
                        }
                        totalOps.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        long startTime = System.nanoTime();
        startLatch.countDown();
        endLatch.await();
        long endTime = System.nanoTime();

        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        double durationMs = (endTime - startTime) / 1_000_000.0;
        double throughput = totalOps.get() / (durationMs / 1000);

        return new BenchmarkResult(durationMs, throughput);
    }

    private static void demoStripeDistribution() {
        System.out.println("--- Demo 4: Stripe Distribution ---");
        StripedHashMap map = new StripedHashMap();

        // Add keys and show which stripe they map to
        System.out.println("Key -> Stripe mapping (NUM_STRIPES = 16):");
        for (int i = 0; i < 32; i++) {
            int stripe = Math.abs(i % 16); // Simplified stripe calculation
            System.out.println("  Key " + String.format("%2d", i) + " -> Stripe " + String.format("%2d", stripe));
        }

        // Put values and verify they're retrievable
        System.out.println("\nVerifying all 32 keys are stored and retrievable:");
        for (int i = 0; i < 32; i++) {
            map.put(i, i * 100);
        }

        boolean allCorrect = true;
        for (int i = 0; i < 32; i++) {
            if (map.get(i) != i * 100) {
                System.out.println("  ERROR: Key " + i + " has wrong value!");
                allCorrect = false;
            }
        }

        if (allCorrect) {
            System.out.println("  All 32 keys verified successfully!");
        }
        System.out.println("Final size: " + map.size());
        System.out.println();
    }

    interface MapOperations {
        int get(Integer key);
        void put(Integer key, Integer value);
        void remove(Integer key);
    }

    static class StripedHashMapAdapter implements MapOperations {
        private final StripedHashMap map = new StripedHashMap();

        @Override
        public int get(Integer key) {
            return map.get(key);
        }

        @Override
        public void put(Integer key, Integer value) {
            map.put(key, value);
        }

        @Override
        public void remove(Integer key) {
            map.remove(key);
        }
    }

    static class CoarseHashMapAdapter implements MapOperations {
        private final CoarseHashMap map = new CoarseHashMap();

        @Override
        public int get(Integer key) {
            return map.get(key);
        }

        @Override
        public void put(Integer key, Integer value) {
            map.put(key, value);
        }

        @Override
        public void remove(Integer key) {
            map.remove(key);
        }
    }

    static class BenchmarkResult {
        final double durationMs;
        final double throughput;

        BenchmarkResult(double durationMs, double throughput) {
            this.durationMs = durationMs;
            this.throughput = throughput;
        }
    }
}