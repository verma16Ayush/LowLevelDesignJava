package com.avr.problems;

import java.util.concurrent.Semaphore;

public class FooBar {
    Semaphore fooSem;
    Semaphore barSem;
    int n;
    FooBar(int n) {
        fooSem = new Semaphore(0);
        barSem = new Semaphore(1);
        this.n = n;
    }

    public void foo(Runnable printFoo) throws InterruptedException {
        for(int i = 0; i < n; i++) {
            fooSem.acquire();
            printFoo.run();
            barSem.release();
        }
    }

    public void bar(Runnable printBar) throws InterruptedException {
        for(int i = 0; i < n; i++) {
            barSem.acquire();
            printBar.run();
            fooSem.release();
        }
    }

    public static void main(String[] args) {
        FooBar fooBar = new FooBar(10);
        Thread t1 = new Thread(() -> {
            try {
                fooBar.foo(() -> System.out.println("foo"));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        Thread t2 = new Thread(() -> {
            try {
                fooBar.bar(() -> System.out.println("bar"));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        t1.start();
        t2.start();
        try {
            t1.join();
            t2.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
    }
}
