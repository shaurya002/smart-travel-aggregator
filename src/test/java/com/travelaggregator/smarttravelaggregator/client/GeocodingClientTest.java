package com.travelaggregator.smarttravelaggregator.client;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.travelaggregator.smarttravelaggregator.config.ProviderProperties;
import com.travelaggregator.smarttravelaggregator.exception.DestinationNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public class GeocodingClientTest {

    private ExchangeFunction exchange;
    private GeocodingClient geocodingClient;

    @BeforeEach
    void setup(){
        exchange = mock(ExchangeFunction.class);
        var provider = new ProviderProperties.Provider("http://localhost", 1000, 2000);
        var properties = new ProviderProperties(provider);

        WebClient webclient = WebClient.builder()
                .baseUrl("http://localhost")
                .exchangeFunction(exchange)
                .build();

        geocodingClient = new GeocodingClient(webclient, properties);
    }

    private void respondsWith(HttpStatus status, String body){
        var builder = ClientResponse.create(status)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);

        ClientResponse response = (body==null)? builder.build() : builder.body(body).build();
        when(exchange.exchange(any(ClientRequest.class))).thenReturn(Mono.just(response));
    }

    private String sentUrl() {
        var captor = ArgumentCaptor.forClass(ClientRequest.class);
        verify(exchange).exchange(captor.capture());
        var url = captor.getValue().url();
        return url.getRawPath() + "?" + url.getRawQuery();
    }


    @Test
    void returnsResultsForParis() throws Exception {
        respondsWith(HttpStatus.OK, Files.readString(Path.of("src/test/resources/samples/geocoding-paris.json")));

        var results = geocodingClient.search("Paris", null).get(3, TimeUnit.SECONDS);

        assertEquals(5, results.size());
        assertEquals("Paris", results.get(0).name());
        assertEquals("FR", results.get(0).countryCode());
        assertEquals("/v1/search?name=Paris&count=5&language=en", sentUrl());

    }

    @Test
    void emptyResultsBecomeNotFound() throws Exception{
        respondsWith(HttpStatus.OK, Files.readString(Path.of("src/test/resources/samples/geocoding-notfound.json")));

        var ex = assertThrows(ExecutionException.class,
                () -> geocodingClient.search("asdfqwerzxcv", null)
                        .get(3, TimeUnit.SECONDS));


        assertEquals(DestinationNotFoundException.class, ex.getCause().getClass());
        assertInstanceOf(DestinationNotFoundException.class, ex.getCause());
    }

    @Test
    void serverErrorFailsTheFuture() {
        respondsWith(HttpStatus.INTERNAL_SERVER_ERROR, null);

        assertThrows(ExecutionException.class,
                () -> geocodingClient.search("Paris", null).get(3, TimeUnit.SECONDS));
    }

}
