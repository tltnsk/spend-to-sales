package com.spendtosales.insights.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;

// the class that talks to Groq
@Component
public class GroqClient {

    private static final Logger log = LoggerFactory.getLogger(GroqClient.class);

    private final RestClient restClient;
    private final String model;

    public GroqClient(@Value("${groq.url}") String url,
                      @Value("${groq.model}") String model,
                      @Value("${groq.api-key}") String apiKey) {
        this.model = model;
        this.restClient = RestClient.builder()
                .baseUrl(url)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .requestFactory(waitAtMost30Seconds())
                .build();
    }

    // send the rules and the question, get the text back
    public String ask(String rules, String question) {
        GroqRequest request = new GroqRequest(model, List.of(
                new GroqMessage("system", rules),
                new GroqMessage("user", question)));
        try {
            return send(request).text();
        } catch (RestClientException e) {
            // we get the real error, the user gets a simple message
            log.warn("Groq did not answer: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The AI is not available right now. Please try again in a minute.");
        }
    }

    private GroqResponse send(GroqRequest request) {
        return restClient.post()
                .uri("/chat/completions")
                .body(request)
                .retrieve()
                .body(GroqResponse.class);
    }

    private JdkClientHttpRequestFactory waitAtMost30Seconds() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(30));
        return factory;
    }
}