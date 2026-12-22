package com.travelaggregator.smarttravelaggregator.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AsyncConfigTest {

    private final ExecutorService asyncExecutor = new AsyncConfig().asyncExecutor();

    @AfterEach
    void tearDown(){
        asyncExecutor.close();
    }

    @Test
    void tasksRunOnVirtualThreads() throws Exception {
        boolean virtualThread = CompletableFuture
                .supplyAsync(()-> Thread.currentThread().isVirtual(), asyncExecutor)
                .get(2, TimeUnit.SECONDS);

        assertTrue(virtualThread);
    }

    @Test
    void threadsAreNamedSoTheyCanBeSpottedInLogs() throws Exception{
        String threadName = CompletableFuture.supplyAsync(()-> Thread.currentThread().getName(), asyncExecutor)
                .get(2, TimeUnit.SECONDS);

        assertTrue(threadName.startsWith("asyncExecutor - "));
    }

    @Test
    void defaultSupplyAsyncDoesNotUseVirtualThreads () throws Exception {
        boolean virtualThread = CompletableFuture
                .supplyAsync(()-> Thread.currentThread().isVirtual())
                .get(2, TimeUnit.SECONDS);

        assertFalse(virtualThread);
    }

    @Test
    void manyBlockingTasksRunConcurrently () throws Exception{
        long start = System.nanoTime();
        List<CompletableFuture<Void>> futures = IntStream.range(0, 200)
                .mapToObj(i -> CompletableFuture.runAsync(()-> {
                    try{
                        Thread.sleep(500);
                    }catch (InterruptedException e){
                        Thread.currentThread().interrupt();
                    }
                }, asyncExecutor))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).get(5, TimeUnit.SECONDS);

        long millis = (System.nanoTime() - start) / 1_000_000;
        assertTrue(millis < 2_000, "took " + millis + " ms");
    }

}
