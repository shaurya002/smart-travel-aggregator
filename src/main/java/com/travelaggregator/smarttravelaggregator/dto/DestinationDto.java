package com.travelaggregator.smarttravelaggregator.dto;

public record DestinationDto(
        String name,
        String country,
        String countryCode,
        double latitude,
        double longitude,
        String timezone,
        long population
) { }
