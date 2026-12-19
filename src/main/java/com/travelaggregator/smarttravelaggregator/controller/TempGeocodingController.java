package com.travelaggregator.smarttravelaggregator.controller;

import com.travelaggregator.smarttravelaggregator.client.GeocodingClient;
import com.travelaggregator.smarttravelaggregator.dto.DestinationDto;
import com.travelaggregator.smarttravelaggregator.mapper.DestinationMapper;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/temp")
public class TempGeocodingController {

    private final GeocodingClient geocodingClient;


    public TempGeocodingController(GeocodingClient geocodingClient) {
        this.geocodingClient = geocodingClient;
    }

    @GetMapping("/geocode")
    public CompletableFuture<List<DestinationDto>> geocode(@RequestParam @NotBlank String city, @RequestParam(required = false) String countryCode) {
        return geocodingClient.search(city, countryCode)
                .thenApply(results -> results.stream()
                        .map(DestinationMapper::toDto)
                        .toList());
    }

}
