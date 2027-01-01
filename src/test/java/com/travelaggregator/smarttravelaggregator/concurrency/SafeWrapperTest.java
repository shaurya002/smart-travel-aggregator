package com.travelaggregator.smarttravelaggregator.concurrency;

import static com.travelaggregator.smarttravelaggregator.concurrency.Safe.Outcome;
import static com.travelaggregator.smarttravelaggregator.concurrency.Safe.safe;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class SafeWrapperTest {

    private ExecutorService executorService;

    @BeforeEach
    void setUp(){
        executorService = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("test-", 0).factory());
    }

    @AfterEach
    void tearDown(){
        executorService.close();
    }

    @Test
    void successBecomesAnOkOutcome() throws Exception {
        Outcome<String> outcome = safe(FakeTasks.slow("Sunny", 100, executorService)).join();
        assertTrue(outcome.isOk());
        assertEquals("Sunny", outcome.data());
        assertNull(outcome.reason());
    }

    @Test
    void failureBecomesAFailedOutcomeInsteadOfAnException() throws Exception {
        Outcome<?> outcome = safe(FakeTasks.failing("Provider Down", executorService)).get(2, TimeUnit.SECONDS);
        assertFalse(outcome.isOk());
        assertEquals("Provider Down", outcome.reason());
        assertNull(outcome.data());
    }

    @Test
    void aSafeFutureNeverFails() {
        CompletableFuture<Outcome<String>> safeFuture = safe(FakeTasks.failing("Provider Down", executorService));
        assertDoesNotThrow(safeFuture::join);
        assertFalse(safeFuture.isCompletedExceptionally());
    }

    @Test
    void errorsAreClassifiedIntoStatuses() throws Exception {
        var notFoundOutcome = safe(this.<String>failingWith(new NoSuchElementException("no city"))).get(2, TimeUnit.SECONDS);
        var unavailableOutcome = safe(this.<String>failingWith(new IllegalStateException("boom"))).get(2, TimeUnit.SECONDS);

        assertEquals(Safe.Status.NOT_FOUND, notFoundOutcome.status());
        assertEquals(Safe.Status.UNAVAILABLE, unavailableOutcome.status());
    }

    private <T> CompletableFuture<T> failingWith(RuntimeException ex) {
        return CompletableFuture.supplyAsync(()->{
            FakeTasks.sleep(100);
            throw ex;
        }, executorService);
    }

    @Test
    void aSlowProviderBecomesATimeoutOutcome() throws Exception {
        var slowOutcome = safe(FakeTasks.slow("late", 2000, executorService)).orTimeout(200, TimeUnit.MILLISECONDS);
        Outcome<?> outcome = safe(slowOutcome).get(2, TimeUnit.SECONDS);
        assertEquals(Safe.Status.TIMEOUT, outcome.status());
    }

    @Test
    void allOfOverSafeFuturesCompletesEvenWhenOneProviderFails() throws Exception {
        long start = System.currentTimeMillis();

        var weatherFuture = safe(FakeTasks.slow("Sunny", 300, executorService));
        var placesFuture = safe(FakeTasks.<String>failing("Provider Down", executorService));
        var countryFuture = safe(FakeTasks.slow("France", 100, executorService));

        CompletableFuture.allOf(weatherFuture, placesFuture, countryFuture).get(2, TimeUnit.SECONDS);

        long elapsed = System.currentTimeMillis() - start;
        assertTrue(elapsed < 500, "AllOf should complete quickly even if one provider fails");
        assertTrue(weatherFuture.join().isOk());
        assertFalse(placesFuture.join().isOk());
        assertEquals("Provider Down", placesFuture.join().reason());
        assertEquals(Safe.Status.UNAVAILABLE, placesFuture.join().status());
        assertTrue(countryFuture.join().isOk());
    }

    @Test
    void aDependentStageCanReactToAFailedPriorSection() throws Exception {
        //mirrors the real scenario - currency needs the country to be successful
        var countryFuture = safe(FakeTasks.<String>failing("Provider Down", executorService));
        Outcome<?> currenyOutcome = countryFuture.thenCompose(c ->
                c.isOk()
                ? safe(FakeTasks.slow("rate for " + c.data(), 100, executorService))
                : CompletableFuture.completedFuture(Safe.Outcome.failed(Safe.Status.UNAVAILABLE, "Cannot get currency rate because country provider failed"))
        ).get(2, TimeUnit.SECONDS);

        assertEquals(Safe.Status.UNAVAILABLE, currenyOutcome.status());
        assertEquals("Cannot get currency rate because country provider failed", currenyOutcome.reason());
    }


}
