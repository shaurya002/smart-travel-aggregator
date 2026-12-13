package com.travelaggregator.smarttravelaggregator.exception;

public class DestinationNotFoundException extends RuntimeException {
    public DestinationNotFoundException(String city) {
        super("No destination found for '" + city + "'");
    }
}
