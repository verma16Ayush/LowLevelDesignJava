package com.avr.concurrencyAndParallelism.coarseAndFineGrainedLocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import lombok.val;

public class StripedHashMap {
    private static final int NUM_STRIPES = 16;
    List<Map<Integer, Integer>> buckets;
    Lock[] locks;

    StripedHashMap() {
        buckets = new ArrayList<>();
        locks = new ReentrantLock[NUM_STRIPES];
        for(int i = 0; i < NUM_STRIPES; i++) {
            buckets.add(new HashMap<>());
            locks[i] = new ReentrantLock();
        }
    }

    private int stripeForKey(Integer key) {
        int hash = key.hashCode();
        int stripe = Math.abs(hash % NUM_STRIPES);
        return stripe;
    }

    public Integer get(Integer key) {
        int stripe = stripeForKey(key);
        Map<Integer, Integer> bucket = buckets.get(stripe);
        Lock lock = locks[stripe];
        lock.lock();
        try {
            return bucket.get(key);
        } finally {
            lock.unlock();
        }
    }

    public void put(Integer key, Integer value) {
        int stripe = stripeForKey(key);
        Map<Integer, Integer> bucket = buckets.get(stripe);
        Lock lock = locks[stripe];
        lock.lock();
        try {
            bucket.put(key, value);
        } finally {
            lock.unlock();
        }
    }

    public void remove(Integer key) {
        int stripe = stripeForKey(key);
        Map<Integer, Integer> bucket = buckets.get(stripe);
        Lock lock = locks[stripe];
        lock.lock();
        try {
            bucket.remove(key);
        } finally {
            lock.unlock();
        }
    }

    public int size() {
        for(Lock lock : locks) {
            lock.lock();
        }
        int size = 0;
        try {

            for(Map<Integer, Integer> bucket : buckets) {
                size += bucket.size();
            }
            return size;
        } finally {
            for(Lock lock : locks) {
                lock.unlock();
            }
        }
    }
}
