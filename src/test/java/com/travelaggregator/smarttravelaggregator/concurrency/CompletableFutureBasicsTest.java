package com.travelaggregator.smarttravelaggregator.concurrency;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

public class CompletableFutureBasicsTest {
    private ExecutorService executorService;

    @BeforeEach
    void setUp() {
        executorService = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("test-executor", 0).factory()
        );
    }

    @AfterEach
    void tearDown() {
        executorService.close();
    }

    @Test
    void supplyAsyncReturnsImmediately() throws Exception {
        long startTime = System.nanoTime();
        CompletableFuture<String> future = FakeTasks.slow("Paris", 500, executorService);
        long elapsedTime = (System.nanoTime() - startTime) / 1_000_000; // Convert to milliseconds

        assertTrue(elapsedTime < 100, "supplyAsync should return immediately, but took " + elapsedTime + " ms");
        assertFalse(future.isDone(), "Future should not be done immediately after supplyAsync");
        assertEquals("Paris", future.get(2, TimeUnit.SECONDS), "Future should eventually complete with the correct value");
        assertTrue(future.isDone(), "Future should be done after get() completes");
    }

    @Test
    void taskRunsOnDifferentThreadThanTheCaller() throws Exception {
        String caller = Thread.currentThread().getName();
        String taskThread = FakeTasks.slow("London", 500, executorService).get(2, TimeUnit.SECONDS);
        assertNotEquals(caller, taskThread, "Task should run on a different thread than the caller");
    }

    @Test
    void thenApplyTransformsResult() throws Exception {
        String result = FakeTasks.slow("paris", 500, executorService)
                .thenApply(String::toUpperCase)
                .get(2, TimeUnit.SECONDS);
        assertEquals("PARIS", result, "Result should be transformed to uppercase");
    }

    @Test
    void chainingDoesNotBlockTheCaller() throws Exception {
        long startTime = System.nanoTime();
        CompletableFuture<String> future = FakeTasks.slow("Berlin", 500, executorService)
                .thenApply(String::toUpperCase)
                .thenApply(s -> s + " is beautiful");
        long elapsedTime = (System.nanoTime() - startTime) / 1_000_000; // Convert to milliseconds

        assertTrue(elapsedTime < 100, "Chaining should not block the caller, but took " + elapsedTime + " ms");
        assertFalse(future.isDone(), "Future should not be done immediately after chaining");
        assertEquals("BERLIN is beautiful", future.get(2, TimeUnit.SECONDS), "Future should eventually complete with the correct transformed value");
        assertTrue(future.isDone(), "Future should be done after get() completes");
    }

    @Test
    void callbacksOnlyRunAfterTheTaskCompletes() throws Exception {
        AtomicBoolean ran = new AtomicBoolean(false);
        CompletableFuture<Void> done = FakeTasks.slow("x", 300, executorService)
                .thenAccept(s -> ran.set(true));

        assertFalse(ran.get(), "Callback should not run before the task completes");
        done.get(2, TimeUnit.SECONDS);
        assertTrue(ran.get(), "Callback should run after the task completes");
    }
}
