package com.travelaggregator.smarttravelaggregator.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class AsyncConfig {

    public static final String ASYNC_EXECUTOR_NAME = "asyncExecutor";

    @Bean(ASYNC_EXECUTOR_NAME)
    ExecutorService asyncExecutor() {
        return Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("asyncExecutor - ", 0).factory()
        );
    }

}
