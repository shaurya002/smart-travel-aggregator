package com.travelaggregator.smarttravelaggregator.concurrency;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.*;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

public class ParallelProofTest {

    private ExecutorService executorService;

    @BeforeEach
    void setup(){
        executorService = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("test - ", 0).factory()
        );
    }

    @AfterEach
    void tearDown(){
        executorService.close();
    }

    private long elapsedTime(long startNanos){
        return (System.nanoTime() - startNanos)/1_000_000;
    }

    private CompletableFuture<Integer> slowNumber(int value, long millis){
        return CompletableFuture.supplyAsync(()-> {
            FakeTasks.sleep(millis);
            return value;
        }, executorService);
    }

    @Test
    void sequentialTakesTheSumOfTheTimes() throws Exception {
        long startNanos = System.nanoTime();

        String a = FakeTasks.slow("A", 1000, executorService).get(3, SECONDS);
        String b = FakeTasks.slow("B", 1000, executorService).get(3, SECONDS);
        String c = FakeTasks.slow("C", 1000, executorService).get(3, SECONDS);

        long elapsed = elapsedTime(startNanos);
        System.out.println("Sequential elapsed time: " + elapsed + " ms");
        assertEquals(List.of("A", "B", "C"), List.of(a, b, c));
        assertTrue(elapsed >=2999, "Elapsed time should be at least 2999 ms, but was: " + elapsed);

    }

    @Test
    void allOfTakesAboutAsLongAsTheSlowestTask() throws Exception {
        long startNanos = System.nanoTime();
        CompletableFuture<String> a = FakeTasks.slow("A", 200, executorService);
        CompletableFuture<String> b = FakeTasks.slow("B", 300, executorService);
        CompletableFuture<String> c = FakeTasks.slow("C", 400, executorService);
        CompletableFuture.allOf(a, b, c).get(3, SECONDS);
        long elapsed = elapsedTime(startNanos);
        System.out.println("Parallel elapsed time: " + elapsed + " ms");
        assertTrue(elapsed <= 500, "Elapsed time should be at least 999 ms, but was: " + elapsed);
    }

    @Test
    void allOfReturnsVoidSoYouReadEachResultAfterwards() throws Exception {
        var a = FakeTasks.slow("A", 1000, executorService);
        var b = FakeTasks.slow("B", 1000, executorService);
        var c = FakeTasks.slow("C", 1000, executorService);

        CompletableFuture<Void> all = CompletableFuture.allOf(a, b, c);

        assertNull(all.get(2, SECONDS));

        assertEquals(List.of("A", "B", "C"), List.of(a.join(), b.join(), c.join()));
    }

    @Test
    void futuresStartWhenCreatedNotWhenAllOfIsCalled() throws Exception {
        long start = System.nanoTime();

        var a = FakeTasks.slow("A", 1000, executorService);
        var b = FakeTasks.slow("B", 1000, executorService);
        var c = FakeTasks.slow("C", 1000, executorService);

        a.get(3, SECONDS);
        b.get(3, SECONDS);
        c.get(3, SECONDS);

        long elapsed = elapsedTime(start);
        System.out.println("Futures start time: " + elapsed + " ms");

        assertTrue(elapsed >= 999, "Elapsed time should be at least 999 ms, but was: " + elapsed);
    }

    @Test
    void thenCombineMergesTwoResultsOfDifferentTypes() throws Exception {
        long start = System.nanoTime();

        CompletableFuture<String> weather = FakeTasks.slow("Sunny", 1000, executorService);
        CompletableFuture<Integer> places = slowNumber(25, 1000);

        String summary = weather.thenCombine(places, (w, p) -> w + " with " + p + " places ").get(3, SECONDS);
        long elapsed = elapsedTime(start);
        System.out.println("thenCombine elapsed time: " + elapsed + " ms");
        assertEquals("Sunny with 25 places ", summary);
        assertTrue(elapsed >= 999, "Elapsed time should be at least 999 ms, but was: " + elapsed);
    }

    @Test
    void geocodeThenParallelBranchesCostsFirstPlusSlowest() throws Exception {
        long start = System.nanoTime();

        String result = FakeTasks.slow("paris", 200, executorService)
                .thenCompose(coordinates -> {
                    var weather = FakeTasks.slow("Sunny", 300, executorService);
                    var places = FakeTasks.slow("25 places", 600, executorService);
                    return weather.thenCombine(places ,(w,p)->w + " / " + p);
                }).get(3, SECONDS);

        long elapsed = elapsedTime(start);
        System.out.println("geocodeThenParallelBranches elapsed time: " + elapsed + " ms");
        assertEquals("Sunny / 25 places", result);
        assertTrue(elapsed >= 799, "Elapsed time should be at least 799 ms, but was: " + elapsed);
        assertTrue(elapsed < 1000, "Elapsed time should be less than 1000 ms, but was: " + elapsed);

    }

    @Test
    void allOfFailsIfAnyTaskFails() throws Exception {
       var okay = FakeTasks.slow("A", 1000, executorService);
       CompletableFuture<String> bad = CompletableFuture.supplyAsync(()->{
           throw new IllegalStateException("downstream down");
       }, executorService);

       CompletableFuture<Void> all = CompletableFuture.allOf(okay, bad);
       var ex = assertThrows(ExecutionException.class, ()-> all.get(2, SECONDS));
       assertInstanceOf(IllegalStateException.class, ex.getCause());
       assertEquals("A", okay.join());
    }

}
