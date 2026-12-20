package com.avr.problems;

import java.util.Arrays;
import java.util.concurrent.locks.StampedLock;

class TwoKeyTaskExecutor {
    StampedLock[] locks;

    public TwoKeyTaskExecutor(int keyCount) {
        locks = new StampedLock[keyCount];
        for(int i = 0; i < locks.length; i++) {
            locks[i] = new StampedLock();
        }
    }

    public void execute(int firstKey, int secondKey, Runnable task) {
        int[] keys = new int[] { firstKey, secondKey };
        Arrays.sort(keys);
        long stamp1 = locks[keys[0]].writeLock();
        try {
            long stamp2 = 0;
            if(keys[0] != keys[1]) {
                stamp2 = locks[keys[1]].writeLock();
            }
            try {
                task.run();
            } finally {
                if(stamp2 != 0)
                    locks[keys[1]].unlockWrite(stamp2);
            }
        } finally {
            locks[keys[0]].unlockWrite(stamp1);
        }
        // task.run() executes while both keys are locked. Do not change or remove this
        // line.
        // task.run();
    }
}

/*
 * For reference, the judge creates and runs threads against your class
 * along these lines, with more threads that all start at the same time
 * to force contention. In an interview, you can write a driver like this
 * yourself to demonstrate the full picture:
 * 
 * public class Main {
 * public static void main(String[] args) throws InterruptedException {
 * TwoKeyTaskExecutor executor = new TwoKeyTaskExecutor(4);
 * int[] counter = {0};
 * 
 * Thread first = new Thread(() -> {
 * for (int i = 0; i < 1000; i++) {
 * executor.execute(1, 2, () -> counter[0]++);
 * }
 * });
 * Thread second = new Thread(() -> {
 * for (int i = 0; i < 1000; i++) {
 * executor.execute(2, 1, () -> counter[0]++);
 * }
 * });
 * 
 * first.start();
 * second.start();
 * 
 * first.join();
 * second.join();
 * 
 * // Both pairs lock key 1 before key 2, so the increments serialize
 * // without deadlock and this always prints 2000.
 * System.out.println(counter[0]);
 * }
 * }
 */