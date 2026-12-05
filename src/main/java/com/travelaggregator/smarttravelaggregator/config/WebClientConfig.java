package com.travelaggregator.smarttravelaggregator.config;

import io.netty.channel.ChannelOption;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

@Configuration
public class WebClientConfig {

    public static final String GEOCODING_API_WEB_CLIENT = "geocodingApiWebClient";

    @Bean(GEOCODING_API_WEB_CLIENT)
    WebClient geocodingApiWebClient(WebClient.Builder webClientBuilder, ProviderProperties providerProperties) {
        return build(webClientBuilder, providerProperties.geocoding());
    }

    private WebClient build(WebClient.Builder webClientBuilder, ProviderProperties.Provider provider){
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, provider.connectTimeoutMs())
                .responseTimeout(Duration.ofMillis(provider.responseTimeoutMs()));

        return webClientBuilder
                .baseUrl(provider.baseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }



}
