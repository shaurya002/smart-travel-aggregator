package com.travelaggregator.smarttravelaggregator.mapper;

import com.travelaggregator.smarttravelaggregator.dto.DestinationDto;
import com.travelaggregator.smarttravelaggregator.dto.GeocodingResult;

public final class DestinationMapper {

    private DestinationMapper() {}

    public static DestinationDto toDto(GeocodingResult result) {
        return new DestinationDto(
                result.name(),
                result.country(),
                result.countryCode(),
                result.latitude(),
                result.longitude(),
                result.timezone(),
                result.population()
        );
    }
}
