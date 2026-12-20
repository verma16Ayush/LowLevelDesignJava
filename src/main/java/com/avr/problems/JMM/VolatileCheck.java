package com.avr.problems.JMM;

public class VolatileCheck {
    private volatile static boolean stop = false; // flip to non-volatile for program to hang
    public static void main(String[] args) throws InterruptedException {
        /*
        what happens when 'non-volatile' stop?
        compiler realises there are no writes to stop happening inside the loop
        so it 'hoists' it, essentially stores it in a register cache and reads it from there
        instead of reading it from the memory something like below
        
        boolean cachedStop = stop
        while(!cachedStop) {
            i++;
        }

        so when the main thread flips the stop, it does not really see it.

        flipping to volatile works because, it tells the compiler to read 
        this field only from the memory directly and it sees all the writes
        from main threads and prevents it from doing that optimization

         */
        Thread t1 = new Thread(() -> {
            long i = 0;
            while (!stop) {
                i++;
            }
            System.out.println("Thread exited");
        });
        t1.start();

        Thread.sleep(1000);

        System.out.println("setting stop to true");
        stop = true;
        t1.join(5000);
        if(t1.isAlive()) {
            System.out.println("t1 still alive after 5s");
        } else {
            System.out.println("t1 exited");
        }
    }
}
