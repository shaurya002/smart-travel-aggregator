package com.travelaggregator.smarttravelaggregator.concurrency;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

public class ThenComposeTest {

    record Coordinates(double latitude, double longitude) {}

    private ExecutorService executorService;

    @BeforeEach
    void setUp() {
        executorService = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("test-executor - ", 0).factory()
        );
    }

    @AfterEach
    void tearDown() {
        executorService.close();
    }

    //Sleep for 500 millisec and return fake coordinates
    private CompletableFuture<Coordinates> fakeGeocode(String city){
        return CompletableFuture.supplyAsync(()->{
            FakeTasks.sleep(500);
            return new Coordinates(48.8566, 2.3522);
        }, executorService);
    }

    //takes the fake coordinates and returns a fake weather report after sleeping for 500 millisec
    private CompletableFuture<String> fakeWeather(Coordinates c){
        return CompletableFuture.supplyAsync(()->{
            FakeTasks.sleep(500);
            return "Sunny at "+ c.latitude() + ", " + c.longitude();
        }, executorService);
    }

    @Test
    void thenApplyWithAFutureReturningFunctionNestsFutures() throws Exception {
        CompletableFuture<CompletableFuture<String>> nestedFuture = fakeGeocode("Paris")
                .thenApply(this::fakeWeather);

        // The result is a nested future, we need to get the inner future first
        CompletableFuture<String> innerFuture = nestedFuture.get(2, TimeUnit.SECONDS);
        assertTrue(nestedFuture.isDone());
        assertFalse(innerFuture.isDone(), "Inner future should not be done immediately after thenApply");
        assertEquals("Sunny at 48.8566, 2.3522", innerFuture.get(2, TimeUnit.SECONDS));
        assertTrue(innerFuture.isDone(), "Inner future should be done after get() completes");
    }

    @Test
    void thenComposeFlattensIntoOneFuture() throws Exception {
        CompletableFuture<String> weatherFuture = fakeGeocode("Paris")
                .thenCompose(this::fakeWeather);
        assertEquals("Sunny at 48.8566, 2.3522", weatherFuture.get(3, TimeUnit.SECONDS));
    }

    @Test
    void dependentCallsRunOneAfterAnother() throws Exception {
        long startTime = System.nanoTime();
        fakeGeocode("Paris")
                .thenCompose(this::fakeWeather)
                .get(3, TimeUnit.SECONDS);
        long elapsedTime = (System.nanoTime() - startTime) / 1_000_000; // Convert to milliseconds
        assertTrue(elapsedTime >= 1000, "Dependent calls should run one after another, but took " + elapsedTime + " ms");
    }

    @Test
    void composingDoesNotBlockTheCaller() throws Exception {
        long startTime = System.nanoTime();
        CompletableFuture<String> weather = fakeGeocode("Paris")
                .thenCompose(this::fakeWeather);
        long elapsedTime = (System.nanoTime() - startTime) / 1_000_000; // Convert to milliseconds
        assertTrue(elapsedTime < 100, "Composing should not block the caller, but took " + elapsedTime + " ms");
        assertFalse(weather.isDone(), "Future should not be done immediately after composing");
        assertEquals("Sunny at 48.8566, 2.3522", weather.get(3, TimeUnit.SECONDS));
        assertTrue(weather.isDone(), "Future should be done after get() completes");
    }

    @Test
    void failureInTheFirstStageSkipsTheSecondStage() throws Exception {
        AtomicBoolean weatherCalled = new AtomicBoolean(false);
        CompletableFuture<String> weather = CompletableFuture.<Coordinates>supplyAsync(() -> {
            throw new IllegalStateException("Geocoding failed");
        }, executorService)
                .thenCompose(c -> {
                    weatherCalled.set(true);
                    return fakeWeather(c);
                });

        var exception = assertThrows(ExecutionException.class, () -> weather.get(2, TimeUnit.SECONDS));
        assertInstanceOf(IllegalStateException.class, exception.getCause());
        assertEquals("Geocoding failed", exception.getCause().getMessage());
        assertFalse(weatherCalled.get(), "Weather should not be called if geocoding fails");
    }





}
