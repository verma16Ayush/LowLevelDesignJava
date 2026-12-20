package com.avr.concurrencyAndParallelism.coarseAndFineGrainedLocks;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class FineGrainedLinkedList {
    class Node {
        int val;
        final Lock lock = new ReentrantLock();
        Node next;
        Node(int val) {
            this.val = val;
        }
    }

    private final Node head;

    public FineGrainedLinkedList() {
        this.head = new Node(-1);
    }

    public void add(int val) {
        Node pred = head;
        pred.lock.lock();
        try {
            Node curr = pred.next;
            while (curr != null) {
                curr.lock.lock();
                try {
                    pred.lock.unlock();
                    pred = curr;
                    curr = curr.next;
                } catch (Exception e) {
                    curr.lock.unlock();
                }
            }
            Node newNode = new Node(val);
            pred.next = newNode;
        } finally {
            pred.lock.unlock();
        }
    }

    public boolean remove(int val) {
        Node pred = head;
        pred.lock.lock();
        try {
            Node curr = pred.next;
            try {
                while (curr != null) {
                    curr.lock.lock();
                    if(curr.val == val) {
                        pred.next = curr.next;
                        return true;
                    }
                    pred.lock.unlock();
                    pred = curr;
                    curr = curr.next;
                }
                return false;
            } catch (RuntimeException e ) {
                curr.lock.unlock();
                return false;
            }
        } finally {
            pred.lock.unlock();
        }
    }
}
