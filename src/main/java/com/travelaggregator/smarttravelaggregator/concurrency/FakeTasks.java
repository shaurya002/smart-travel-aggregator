package com.travelaggregator.smarttravelaggregator.concurrency;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
final class FakeTasks {

    private FakeTasks() {
        // Private constructor to prevent instantiation
    }

    static CompletableFuture<String> slow(String value, long millis, Executor executor) {
        return CompletableFuture.supplyAsync(()->{
            sleep(millis);
            return value;
        }, executor);
    }

    static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** Pretends to be a provider that fails after a short delay. */
    static <T> CompletableFuture<T> failing(String msg, Executor executor) {
        return CompletableFuture.supplyAsync(()->{
            sleep(100);
            throw new IllegalStateException(msg);
        }, executor);
    }

   static Throwable unwrap(Throwable ex){
        return (ex instanceof CompletionException && ex.getCause() != null)
                ? ex.getCause():ex;
   }


}
