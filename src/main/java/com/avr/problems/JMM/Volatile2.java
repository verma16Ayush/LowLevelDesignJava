package com.avr.problems.JMM;

public class Volatile2 {
    static class Val {
        boolean stop = false;
        void run() {
            long i = 0;
            while (!stop) {
                i++;
            }
        }

        void stop() {
            this.stop = true;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        var val = new Val();
        Thread t1 = new Thread(() -> {
            val.run();
        });

        Thread t2 = new Thread(() -> val.stop());

        t1.start();
        Thread.sleep(2000);
        t2.start();

        t1.join(10000);
        t2.join(10000);
        if(t1.isAlive() || t2.isAlive())
            System.out.println("lol ded");
    }
}
