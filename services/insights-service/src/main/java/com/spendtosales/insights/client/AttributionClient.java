package com.spendtosales.insights.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// asks attribution-service for the numbers of the dashboard
@Component
public class AttributionClient {

    private static final Logger log = LoggerFactory.getLogger(AttributionClient.class);

    private final RestClient restClient;

    public AttributionClient(@Value("${attribution.url}") String url) {
        this.restClient = RestClient.create(url);
    }

    public List<ChannelNumbers> channels(String token) {
        try {
            ChannelNumbers[] channels = restClient.get()
                    .uri("/api/v1/metrics/channels")
                    .header("Authorization", "Bearer " + token)
                    .retrieve()
                    .body(ChannelNumbers[].class);
            return List.of(channels);
        } catch (RestClientException e) {
            log.warn("Attribution did not answer: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "We could not load your numbers. Please try again in a minute.");
        }
    }
}