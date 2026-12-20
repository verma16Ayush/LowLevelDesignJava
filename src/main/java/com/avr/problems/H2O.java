package com.avr.problems;

import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Semaphore;

class H2O {
    private Semaphore hSem;
    private Semaphore oSem;
    private CyclicBarrier barrier;
    public H2O() {
        hSem = new Semaphore(2);
        oSem = new Semaphore(1);
        barrier = new CyclicBarrier(3, () -> System.out.println("all threads reached here"));
    }

    public void hydrogen(Runnable releaseHydrogen) throws InterruptedException {
        try {
            hSem.acquire();
            releaseHydrogen.run();
            awaitMolecule();
        } finally {
            hSem.release();
        }
    }

    public void oxygen(Runnable releaseOxygen) throws InterruptedException {
        try {
            oSem.acquire();
            // releaseOxygen.run() outputs "O". Do not change or remove this line.
            releaseOxygen.run();
            awaitMolecule();
        } finally {
            oSem.release();
        }
    }

    private void awaitMolecule() throws InterruptedException {
        try {
            barrier.await();
        } catch (BrokenBarrierException e) {
            System.out.println(e.getMessage());
        }
    }
    public static void main(String[] args) throws InterruptedException {
        H2O h2o = new H2O();
        StringBuilder output = new StringBuilder();

        Runnable releaseHydrogen = () -> {
            synchronized (output) {
                output.append('H');
            }
        };
        Runnable releaseOxygen = () -> {
            synchronized (output) {
                output.append('O');
            }
        };

        String water = "HHHHHHHHHHHHHHHHHHOOOOOOOOO";
        Thread[] atoms = new Thread[water.length()];
        for (int i = 0; i < water.length(); i++) {
            if (water.charAt(i) == 'H') {
                atoms[i] = new Thread(() -> {
                    try {
                        h2o.hydrogen(releaseHydrogen);
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                    }
                });
            } else {
                atoms[i] = new Thread(() -> {
                    try {
                        h2o.oxygen(releaseOxygen);
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
            atoms[i].start();
        }
        for (Thread atom : atoms) {
            atom.join();
        }

        int molecules = 0;
        for (int i = 0; i + 2 < output.length(); i += 3) {
            int hydrogens = 0;
            for (int j = i; j < i + 3; j++) {
                if (output.charAt(j) == 'H') {
                    hydrogens++;
                }
            }
            if (hydrogens == 2) {
                molecules++;
            }
        }

        // Every group of three atoms bonds as two H and one O, so this always prints 2.
        System.out.println(molecules);
    }
}

/*
For reference, the judge creates one thread per atom in the water string
along these lines. In an interview, you can write a driver like this
yourself to demonstrate the full picture:

public class Main {
    
}
*/