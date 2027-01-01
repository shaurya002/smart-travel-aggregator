package com.travelaggregator.smarttravelaggregator.concurrency;

import java.util.NoSuchElementException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

public class Safe {
    private Safe(){}

    enum Status {
        OK,
        NOT_FOUND,
        TIMEOUT,
        UNAVAILABLE
    }

    record Outcome<T>(Status status, T data, String reason){

        static <T> Outcome<T> ok(T data){
            return new Outcome<>(Status.OK, data, null);
        }

        static <T> Outcome<T> failed(Status status, String reason){
            return new Outcome<>(status, null, reason);
        }

        boolean isOk(){
            return status == Status.OK;
        }

    }

    /** The returned future never fails */
    static <T>CompletableFuture<Outcome<T>> safe(CompletableFuture<T> future){
        return future.handle((value, ex) -> {
            if(ex==null){
                return Outcome.ok(value);
            }
            Throwable cause = FakeTasks.unwrap(ex);
            return Outcome.failed(classify(cause), cause.getMessage());
        });
    }

    static Status classify(Throwable ex){
        if(ex instanceof TimeoutException){
            return Status.TIMEOUT;
        }
        if(ex instanceof NoSuchElementException){
            return Status.NOT_FOUND;
        }
        return Status.UNAVAILABLE;
    }

}
