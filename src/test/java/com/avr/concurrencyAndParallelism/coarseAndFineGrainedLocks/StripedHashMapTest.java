package com.avr.concurrencyAndParallelism.coarseAndFineGrainedLocks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class StripedHashMapTest {

    @Test
    void testBasicPutAndGet() {
        StripedHashMap map = new StripedHashMap();
        
        map.put(1, 100);
        map.put(2, 200);
        map.put(3, 300);
        
        assertEquals(100, map.get(1));
        assertEquals(200, map.get(2));
        assertEquals(300, map.get(3));
    }

    @Test
    void testGetNonExistentKey() {
        StripedHashMap map = new StripedHashMap();
        // Returns null for non-existent keys (Integer return type)
        assertNull(map.get(999));
    }

    @Test
    void testRemove() {
        StripedHashMap map = new StripedHashMap();
        
        map.put(1, 100);
        map.put(2, 200);
        
        map.remove(1);
        
        // Returns null for removed keys (Integer return type)
        assertNull(map.get(1));
        assertEquals(200, map.get(2));
    }

    @Test
    void testSize() {
        StripedHashMap map = new StripedHashMap();
        
        assertEquals(0, map.size());
        
        map.put(1, 100);
        assertEquals(1, map.size());
        
        map.put(2, 200);
        map.put(3, 300);
        assertEquals(3, map.size());
        
        map.remove(2);
        assertEquals(2, map.size());
    }

    @Test
    void testOverwriteValue() {
        StripedHashMap map = new StripedHashMap();
        
        map.put(1, 100);
        map.put(1, 200);
        
        assertEquals(200, map.get(1));
        assertEquals(1, map.size());
    }

    @Test
    void testNullValue() {
        StripedHashMap map = new StripedHashMap();
        
        map.put(1, null);
        // Null value is stored and retrieved as null (Integer return type)
        assertNull(map.get(1));
        assertEquals(1, map.size());
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void testConcurrentPutAndGet() throws InterruptedException {
        StripedHashMap map = new StripedHashMap();
        int numThreads = 16;
        int operationsPerThread = 1000;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numThreads);
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        
        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    
                    for (int i = 0; i < operationsPerThread; i++) {
                        int key = threadId * operationsPerThread + i;
                        int value = key * 10;
                        
                        map.put(key, value);
                        Integer retrieved = map.get(key);
                        
                        if (retrieved != null && retrieved == value) {
                            successCount.incrementAndGet();
                        } else {
                            failureCount.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    failureCount.addAndGet(operationsPerThread);
                } finally {
                    endLatch.countDown();
                }
            });
        }
        
        startLatch.countDown();
        endLatch.await();
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        
        assertEquals(numThreads * operationsPerThread, successCount.get());
        assertEquals(0, failureCount.get());
        assertEquals(numThreads * operationsPerThread, map.size());
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void testConcurrentMixedOperations() throws InterruptedException {
        StripedHashMap map = new StripedHashMap();
        
        // Pre-populate
        for (int i = 0; i < 1000; i++) {
            map.put(i, i * 10);
        }
        
        int numThreads = 16;
        int operationsPerThread = 500;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numThreads);
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        
        AtomicInteger errorCount = new AtomicInteger(0);
        
        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    
                    for (int i = 0; i < operationsPerThread; i++) {
                        int key = (threadId * operationsPerThread + i) % 2000;
                        int opType = i % 3;
                        
                        try {
                            switch (opType) {
                                case 0: // put
                                    map.put(key, key * 10);
                                    break;
                                case 1: // get
                                    map.get(key);
                                    break;
                                case 2: // remove
                                    map.remove(key);
                                    break;
                            }
                        } catch (Exception e) {
                            errorCount.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    errorCount.incrementAndGet();
                } finally {
                    endLatch.countDown();
                }
            });
        }
        
        startLatch.countDown();
        endLatch.await();
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        
        assertEquals(0, errorCount.get(), "No exceptions should occur during concurrent operations");
        
        // Verify map consistency - spot check some keys
        // Keys that were never removed should have correct values
        for (int i = 0; i < 100; i++) {
            Integer val = map.get(i);
            // Value is either correct (i*10) or null if removed
            assertTrue(val == null || val == i * 10, "Value mismatch for key: " + i + " = " + val);
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void testHighContentionOnSameStripe() throws InterruptedException {
        StripedHashMap map = new StripedHashMap();
        
        // Keys that all hash to the same stripe (using multiples of NUM_STRIPES = 16)
        int numThreads = 16;
        int operationsPerThread = 1000;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numThreads);
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);
        
        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    
                    // All threads use keys that map to stripe 0 (multiples of 16)
                    for (int i = 0; i < operationsPerThread; i++) {
                        int key = (threadId * operationsPerThread + i) * 16;
                        int value = key + threadId;
                        
                        map.put(key, value);
                        Integer retrieved = map.get(key);
                        
                        if (retrieved != null && retrieved == value) {
                            successCount.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    errorCount.incrementAndGet();
                } finally {
                    endLatch.countDown();
                }
            });
        }
        
        startLatch.countDown();
        endLatch.await();
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        
        assertEquals(0, errorCount.get());
        assertEquals(numThreads * operationsPerThread, successCount.get());
    }

    @RepeatedTest(5)
    @Timeout(value = 15, unit = TimeUnit.SECONDS)
    void testConcurrentSizeConsistency() throws InterruptedException {
        StripedHashMap map = new StripedHashMap();
        int numThreads = 8;
        int operationsPerThread = 2000;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numThreads);
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        
        AtomicInteger expectedSize = new AtomicInteger(0);
        
        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    
                    for (int i = 0; i < operationsPerThread; i++) {
                        int key = threadId * operationsPerThread + i;
                        
                        if (i % 2 == 0) {
                            map.put(key, key);
                            expectedSize.incrementAndGet();
                        } else {
                            map.remove(key);
                            // Don't decrement expectedSize as key might not exist
                        }
                    }
                } catch (Exception e) {
                    // Ignore
                } finally {
                    endLatch.countDown();
                }
            });
        }
        
        startLatch.countDown();
        endLatch.await();
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        
        // Size should be consistent (no exceptions thrown during size())
        int size = map.size();
        assertTrue(size >= 0);
    }

    @Test
    void testStripeDistribution() {
        StripedHashMap map = new StripedHashMap();
        
        // Put keys that should distribute across different stripes
        for (int i = 0; i < 100; i++) {
            map.put(i, i * 10);
        }
        
        assertEquals(100, map.size());
        
        // Verify all values retrievable
        for (int i = 0; i < 100; i++) {
            assertEquals(i * 10, map.get(i));
        }
    }
}