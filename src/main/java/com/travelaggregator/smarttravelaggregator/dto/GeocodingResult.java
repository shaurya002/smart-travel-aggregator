package com.travelaggregator.smarttravelaggregator.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GeocodingResult(
        Long id,
        String name,
        Double latitude,
        Double longitude,
        String country,
        @JsonProperty("country_code") String countryCode,
        String timezone,
        Long population
) { }
