package com.spendtosales.insights.client;

import java.util.List;

// what Groq sends back
public record GroqResponse(List<Choice> choices) {

    public record Choice(GroqMessage message) {
    }

    public String text() {
        return choices.getFirst().message().content();
    }
}