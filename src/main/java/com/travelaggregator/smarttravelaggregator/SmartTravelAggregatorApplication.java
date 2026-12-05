package com.travelaggregator.smarttravelaggregator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SmartTravelAggregatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartTravelAggregatorApplication.class, args);
    }

}
