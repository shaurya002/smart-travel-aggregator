package com.travelaggregator.smarttravelaggregator.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.providers")
public record ProviderProperties(@NotNull @Valid Provider geocoding) {

    public record Provider(
            @NotBlank String baseUrl,
            @Positive int connectTimeoutMs,
            @Positive int responseTimeoutMs
    ) { }
}
