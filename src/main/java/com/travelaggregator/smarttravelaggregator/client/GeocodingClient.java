package com.travelaggregator.smarttravelaggregator.client;

import com.travelaggregator.smarttravelaggregator.config.ProviderProperties;
import com.travelaggregator.smarttravelaggregator.config.WebClientConfig;
import com.travelaggregator.smarttravelaggregator.dto.GeocodingResponse;
import com.travelaggregator.smarttravelaggregator.dto.GeocodingResult;
import com.travelaggregator.smarttravelaggregator.exception.DestinationNotFoundException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Component
public class GeocodingClient {

    private static final int COUNT = 5;
    private static final String LANGUAGE = "en";
    private final WebClient webClient;
    private final Duration timeout;

    public GeocodingClient(@Qualifier(WebClientConfig.GEOCODING_API_WEB_CLIENT) WebClient webClient, ProviderProperties providerProperties) {
        this.webClient = webClient;
        this.timeout = Duration.ofMillis(providerProperties.geocoding().responseTimeoutMs());
    }

    public CompletableFuture<List<GeocodingResult>> search(String city, String countryCode) {
        return webClient.get()
                .uri(uriBuilder -> {
                    var b = uriBuilder.path("/v1/search")
                            .queryParam("name", "{name}")
                            .queryParam("count", COUNT)
                            .queryParam("language", LANGUAGE);

                    if (countryCode != null && !countryCode.isBlank()) {
                        b.queryParam("countryCode", countryCode);
                    }

                    return b.build(Map.of("name", city));
                })
                .retrieve()
                .bodyToMono(GeocodingResponse.class)
                .timeout(timeout)
                .flatMap(response -> isEmpty(response)
                    ? Mono.error(new DestinationNotFoundException(city))
                    : Mono.just(response.results()))
                .toFuture();
    }

    private boolean isEmpty(GeocodingResponse response) {
        return response == null || response.results() == null || response.results().isEmpty();
    }
}
