package com.travelaggregator.smarttravelaggregator.mapper;

import static org.junit.jupiter.api.Assertions.*;

import com.travelaggregator.smarttravelaggregator.dto.DestinationDto;
import com.travelaggregator.smarttravelaggregator.dto.GeocodingResult;
import org.junit.jupiter.api.Test;

class DestinationMapperTest {

    @Test
    void mapsAllFields() {
        var result = new GeocodingResult(1L, "Paris", 48.85341, 2.3488,
                "France", "FR", "Europe/Paris", 2138551L);

        DestinationDto dto = DestinationMapper.toDto(result);

        assertEquals("Paris", dto.name());
        assertEquals("France", dto.country());
        assertEquals("FR", dto.countryCode());
        assertEquals(48.85341, dto.latitude());
        assertEquals(2.3488, dto.longitude());
        assertEquals("Europe/Paris", dto.timezone());
        assertEquals(2138551L, dto.population());
    }

    @Test
    void mapsResultWithMissingPopulation() {
        var result = new GeocodingResult(1L, "Paris", 48.85341, 2.3488,
                "France", "FR", "Europe/Paris", null);

        DestinationDto dto = DestinationMapper.toDto(result);

        assertNull(dto.population());
        assertEquals("Paris", dto.name());
    }
}