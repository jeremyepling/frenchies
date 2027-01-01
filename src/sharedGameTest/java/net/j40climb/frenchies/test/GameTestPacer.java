package net.j40climb.frenchies.test;

import java.util.concurrent.TimeUnit;

/** Let asynchronous workers run while a sprinting GameTest waits for an observable condition. */
final class GameTestPacer {
    private long lastPoll = System.nanoTime();

    void yieldToWorkers() {
        // Return every tick so the server can drain its own callbacks. Server work signals
        // can consume a park permit before the interval elapses.
        long remaining = TimeUnit.MILLISECONDS.toNanos(2) - (System.nanoTime() - lastPoll);
        if (remaining > 0) {
            try {
                TimeUnit.NANOSECONDS.sleep(remaining);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new AssertionError("Interrupted while waiting for GameTest workers", interrupted);
            }
        }
        lastPoll = System.nanoTime();
    }
}
