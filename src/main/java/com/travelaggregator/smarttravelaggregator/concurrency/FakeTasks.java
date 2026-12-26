package com.travelaggregator.smarttravelaggregator.concurrency;

import java.util.concurrent.CompletableFuture;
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


}
