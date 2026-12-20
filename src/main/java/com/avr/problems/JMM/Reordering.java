package com.avr.problems.JMM;

public class Reordering {
    static volatile boolean ready = false;
    static int value = 0;

    public static void main(String[] args) throws InterruptedException {
        int trials = 200_000;
        int staleReads = 0;

        for(int i = 0; i < trials; i++) {
            value = 0;
            ready = false;
            int[] observed = new int[]{-1};

            Thread w = new Thread(() -> {
                value = 42;
                ready = true;
            });

            Thread r = new Thread(() -> {
                while (!ready) {
                    
                }
                observed[0] = value;
            });

            r.start();
            w.start();

            w.join(2000);
            r.join(2000);

            if(r.isAlive() || w.isAlive()) {
                System.out.println("trial " + i + ": thread hung");
                
            }

            if(observed[0] != 42) {
                staleReads++;
                System.out.println("trial " + i + " stale read: " + observed[0]);
            }
        }

        System.out.println("stale reads: " + staleReads + " / " + trials);
    }
}
