package com.vinsguru.netflux.recommendation.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record RemoteServiceProperties(Service movieService,
                                      Service userService) {

    public record Service(String baseUrl) {
    }
}
