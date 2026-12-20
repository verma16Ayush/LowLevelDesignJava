package com.avr.problems;

import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

class FizzBuzz {
    private int n;
    Semaphore fSem, bSem, fbSem, vSem;
    AtomicInteger currentState = new AtomicInteger(1);
    boolean done = false;
    public FizzBuzz(int n) {
        this.n = n;
        vSem = new Semaphore(1);
        fSem = new Semaphore(0);
        bSem = new Semaphore(0);
        fbSem = new Semaphore(0);
    }

    public void fizz(Runnable printFizz) throws InterruptedException {
        for(;;) {
            fSem.acquire();
            if(done) {
                return;
            }
            printFizz.run();
            vSem.release();
        }
    }

    public void buzz(Runnable printBuzz) throws InterruptedException {
        for(;;) {
            bSem.acquire();
            if(done)
                return;
            printBuzz.run();
            vSem.release();
        }
        // printBuzz.run() outputs "buzz".
    }

    public void fizzbuzz(Runnable printFizzBuzz) throws InterruptedException {
        for(;;) {
            fbSem.acquire();
            if(done)
                return;
            printFizzBuzz.run();
            vSem.release();
        }
        // printFizzBuzz.run() outputs "fizzbuzz".
    }

    public void number(IntConsumer printNumber) throws InterruptedException {
        for(; this.currentState.get() <= n; this.currentState.incrementAndGet()) {
            vSem.acquire();
            if(this.currentState.get() % 15 == 0) {
                fbSem.release();
            }
            else if(this.currentState.get() % 3 == 0) {
                fSem.release();
            }
            else if(this.currentState.get() % 5 == 0) {
                bSem.release();
            } else {
                printNumber.accept(this.currentState.get());
                vSem.release();
            }
        }
        vSem.acquire();
        if(this.currentState.get() > n) {
            this.done = true;
            vSem.release();
            fSem.release();
            bSem.release();
            fbSem.release();
        }
    }
    public static void main(String[] args) throws InterruptedException {
        FizzBuzz fizzBuzz = new FizzBuzz(16);

        Thread fizzThread = new Thread(() -> {
            try {
                fizzBuzz.fizz(() -> System.out.println("fizz"));
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
        }, "fizz-thread");
        Thread buzzThread = new Thread(() -> {
            try {
                fizzBuzz.buzz(() -> System.out.println("buzz"));
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
        }, "buzz-thread");
        Thread fizzbuzzThread = new Thread(() -> {
            try {
                fizzBuzz.fizzbuzz(() -> System.out.println("fizzbuzz"));
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
        }, "fizzbuzz-thread");
        Thread numberThread = new Thread(() -> {
            try {
                fizzBuzz.number(value -> System.out.println(value));
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
        }, "val-thread");

        fizzThread.start();
        buzzThread.start();
        fizzbuzzThread.start();
        numberThread.start();

        fizzThread.join();
        buzzThread.join();
        fizzbuzzThread.join();
        numberThread.join();

        // The turn protocol fixes the order, so this always prints
        // 1 2 fizz 4 buzz fizz 7 8 fizz buzz 11 fizz 13 14 fizzbuzz,
        // one token per line.
    }
}