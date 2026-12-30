package com.travelaggregator.smarttravelaggregator.concurrency;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FailureHandlingTest {

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        executor = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("test-", 0).factory());
    }

    @AfterEach
    void tearDown() {
        executor.close();
    }

    @Test
    void joinWrapsTheFailureInCompletionException() {
        CompletableFuture<String> f = FakeTasks.failing("boom", executor);

        var ex = assertThrows(CompletionException.class, f::join);

        assertInstanceOf(IllegalStateException.class, ex.getCause());
        assertEquals("boom", ex.getCause().getMessage());
    }

    @Test
    void getWrapsTheFailureInExecutionException() {
        CompletableFuture<String> f = FakeTasks.failing("boom", executor);

        var ex = assertThrows(ExecutionException.class, () -> f.get(2, SECONDS));

        assertInstanceOf(IllegalStateException.class, ex.getCause());
    }

    @Test
    void exceptionallyProvidesAFallbackValue() throws Exception {
        String result = FakeTasks.<String>failing("boom", executor)
                .exceptionally(ex -> "fallback")
                .get(2, SECONDS);

        assertEquals("fallback", result);
    }

    @Test
    void exceptionallyReceivesAWrappedException() throws Exception {
        AtomicReference<Throwable> seen = new AtomicReference<>();

        FakeTasks.<String>failing("boom", executor)
                .exceptionally(ex -> {
                    seen.set(ex);
                    return "fallback";
                })
                .get(2, SECONDS);

        assertInstanceOf(CompletionException.class, seen.get());
        assertInstanceOf(IllegalStateException.class, FakeTasks.unwrap(seen.get()));
    }

    @Test
    void exceptionallyIsIgnoredWhenTheTaskSucceeds() throws Exception {
        String result = FakeTasks.slow("Paris", 100, executor)
                .exceptionally(ex -> "fallback")
                .get(2, SECONDS);

        assertEquals("Paris", result);
    }

    @Test
    void handleSeesBothOutcomesInOnePlace() throws Exception {
        String ok = FakeTasks.slow("Paris", 100, executor)
                .handle((value, ex) -> ex == null ? "ok:" + value : "failed")
                .get(2, SECONDS);

        String failed = FakeTasks.<String>failing("boom", executor)
                .handle((value, ex) -> ex == null
                        ? "ok:" + value
                        : "failed:" + FakeTasks.unwrap(ex).getMessage())
                .get(2, SECONDS);

        assertEquals("ok:Paris", ok);
        assertEquals("failed:boom", failed);
    }

    @Test
    void whenCompleteObservesButDoesNotChangeASuccess() throws Exception {
        AtomicReference<String> seen = new AtomicReference<>();

        String result = FakeTasks.slow("Paris", 100, executor)
                .whenComplete((value, ex) -> seen.set(value))
                .get(2, SECONDS);

        assertEquals("Paris", result);
        assertEquals("Paris", seen.get());
    }

    @Test
    void whenCompleteObservesButDoesNotSwallowAFailure() {
        AtomicReference<Throwable> seen = new AtomicReference<>();

        CompletableFuture<String> f = FakeTasks.<String>failing("boom", executor)
                .whenComplete((value, ex) -> seen.set(ex));

        var ex = assertThrows(ExecutionException.class, () -> f.get(2, SECONDS));

        assertNotNull(seen.get());                       // the callback saw the error
        assertInstanceOf(IllegalStateException.class, ex.getCause()); // and it still failed
    }

    @Test
    void laterStagesAreSkippedAfterAFailure() {
        AtomicBoolean ran = new AtomicBoolean(false);

        CompletableFuture<String> f = FakeTasks.<String>failing("boom", executor)
                .thenApply(s -> {
                    ran.set(true);
                    return s.toUpperCase();
                });

        assertThrows(ExecutionException.class, () -> f.get(2, SECONDS));
        assertFalse(ran.get());
    }

    @Test
    void recoveringMidChainLetsLaterStagesContinue() throws Exception {
        String result = FakeTasks.<String>failing("boom", executor)
                .exceptionally(ex -> "recovered")
                .thenApply(String::toUpperCase)
                .get(2, SECONDS);

        assertEquals("RECOVERED", result);
    }

    @Test
    void unwrapReturnsTheRealCauseOrTheSameException() {
        var cause = new IllegalStateException("real");

        assertSame(cause, FakeTasks.unwrap(new CompletionException(cause)));
        assertSame(cause, FakeTasks.unwrap(cause));
    }
}